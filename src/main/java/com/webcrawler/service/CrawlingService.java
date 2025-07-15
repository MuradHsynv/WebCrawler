package com.webcrawler.service;

import com.webcrawler.entity.CrawlData;
import com.webcrawler.entity.CrawlJob;
import com.webcrawler.entity.Website;
import com.webcrawler.enums.CrawlStatus;
import com.webcrawler.exception.CrawlingException;
import com.webcrawler.repository.CrawlDataRepository;
import com.webcrawler.repository.CrawlJobRepository;
import com.webcrawler.repository.WebsiteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.jsoup.select.Elements;
import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.chrome.ChromeDriver;
import org.openqa.selenium.chrome.ChromeOptions;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.annotation.PreDestroy;
import java.net.URI;
import java.security.MessageDigest;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Service
@RequiredArgsConstructor
@Slf4j
public class CrawlingService {

    private final WebsiteRepository websiteRepository;
    private final CrawlDataRepository crawlDataRepository;
    private final CrawlJobRepository crawlJobRepository;
    private final ChangeDetectionService changeDetectionService;

    @Value("${webcrawler.use-selenium:false}")
    private boolean useSelenium;

    @Value("${webcrawler.virtual-threads.enabled:true}")
    private boolean virtualThreadsEnabled;

    private final ExecutorService virtualExecutor = Executors.newVirtualThreadPerTaskExecutor();

    @PreDestroy
    public void cleanup() {
        virtualExecutor.shutdown();
    }

    @Async
    @Transactional
    public CompletableFuture<CrawlJob> crawlWebsiteAsync(Website website) {
        return CompletableFuture.completedFuture(crawlWebsite(website));
    }

    @Transactional
    public CrawlJob crawlWebsite(Website website) {
        CrawlJob job = new CrawlJob();
        job.setWebsite(website);
        job.setStatus(CrawlStatus.RUNNING);
        job.setStartedAt(LocalDateTime.now());
        job = crawlJobRepository.save(job);

        long startTime = System.currentTimeMillis();

        try {
            log.info("Starting crawl for website: {}", website.getUrl());

            List<CrawlData> crawledItems = useSelenium ?
                    crawlWithSelenium(website) :
                    crawlWithJsoup(website);

            int newItems = 0;
            int processedItems = 0;

            for (CrawlData item : crawledItems) {
                try {
                    boolean isNew = changeDetectionService.isNewOrChanged(item);
                    processedItems++;

                    if (isNew) {
                        item.setIsNew(true);
                        crawlDataRepository.save(item);
                        newItems++;
                        log.debug("Saved new item: {}", item.getTitle());
                    } else {
                        log.debug("Skipped existing item: {}", item.getTitle());
                    }
                } catch (Exception e) {
                    log.warn("Failed to process item: {} - {}", item.getTitle(), e.getMessage());
                }
            }

            job.setStatus(CrawlStatus.COMPLETED);
            job.setItemsFound(processedItems);
            job.setNewItems(newItems);
            job.setCompletedAt(LocalDateTime.now());
            job.setExecutionTimeMs(System.currentTimeMillis() - startTime);

            website.setLastCrawlTime(LocalDateTime.now());
            website.setLastSuccessTime(LocalDateTime.now());
            website.setFailureCount(0);
            websiteRepository.save(website);

            log.info("Completed crawl for website: {}. Found {} items, {} new",
                    website.getUrl(), processedItems, newItems);

        } catch (Exception e) {
            log.error("Error crawling website: {}", website.getUrl(), e);

            job.setStatus(CrawlStatus.FAILED);
            job.setErrorMessage(e.getMessage());
            job.setCompletedAt(LocalDateTime.now());
            job.setExecutionTimeMs(System.currentTimeMillis() - startTime);

            website.setFailureCount(website.getFailureCount() + 1);
            website.setLastCrawlTime(LocalDateTime.now());
            websiteRepository.save(website);
        }

        return crawlJobRepository.save(job);
    }
    private List<CrawlData> crawlWithJsoup(Website website) throws Exception {

        Document doc = Jsoup.connect(website.getUrl())
                .userAgent(website.getUserAgent() != null ?
                        website.getUserAgent() :
                        "Mozilla/5.0 (compatible; WebCrawler/1.0)")
                .timeout(30000)
                .get();

        Elements elements = doc.select(website.getCssSelector());

        List<Future<CrawlData>> futures = new ArrayList<>();

        for (Element element : elements) {

            Future<CrawlData> future = virtualExecutor.submit(() -> {
                try {
                    return processElementWithVirtualTread(website, element);
                } catch (Exception e) {
                    log.warn(e.getMessage());
                    return null;
                }
            });
            futures.add(future);
        }

        List<CrawlData> results = new ArrayList<>();
        for (Future<CrawlData> future : futures) {
            try {
                CrawlData data = future.get();
                if (data != null) {
                    results.add(data);
                }
            } catch (Exception e) {
                log.warn(e.getMessage());
            }
        }
        return results;
    }

    private CrawlData processElementWithVirtualTread(Website website, Element element){
        CrawlData data = new CrawlData();
        data.setWebsite(website);
        data.setTitle(element.text());
        data.setContent(element.html());

        String sourceUrl = element.absUrl("href");
        data.setSourceUrl(sourceUrl);

        if (sourceUrl != null && !sourceUrl.isEmpty()) {
            try {
                Document detailDoc = Jsoup.connect(sourceUrl)
                        .userAgent("Mozilla/5.0 (compatible; WebCrawler/1.0)")
                        .timeout(10000)
                        .get();

                String description = detailDoc.select("meta[name=description]").attr("content");
                String keywords = detailDoc.select("meta[name=keywords]").attr("content");

                if (!description.isEmpty() || !keywords.isEmpty()) {
                    String metadata = String.format("{\"description\":\"%s\",\"keywords\":\"%s\"}",
                            description.replace("\"", "\\\""),
                            keywords.replace("\"", "\\\""));
                    data.setMetadata(metadata);
                }

            } catch (Exception e) {
                log.debug("Could not fetch details for URL: {} - {}", sourceUrl, e.getMessage());
            }
        }
        String normalizedUrl = normalizeUrl(sourceUrl);
        data.setContentHash(generateHash(element.text(), normalizedUrl, element.html()));

        return data;
    }

    private List<CrawlData> crawlWithSelenium(Website website) throws Exception {

        ChromeOptions options = new ChromeOptions();

        options.addArguments("--headless");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--window-size=1920,1080");

        WebDriver driver = new ChromeDriver(options);
        List<CrawlData> results = new ArrayList<>();

        try {
            driver.get(website.getUrl());
            Thread.sleep(2000);

            List<WebElement> elements = driver.findElements(By.cssSelector(website.getCssSelector()));
            List<ElementData> elementDataList = new ArrayList<>();
            for (WebElement element : elements) {
                try {
                    ElementData elementData = new ElementData(
                            element.getText(),
                            element.getAttribute("innerHTML"),
                            element.getAttribute("href")
                    );
                    elementDataList.add(elementData);
                } catch (Exception e) {
                    log.warn(e.getMessage());
                }
            }
            List<Future<CrawlData>> futures = new ArrayList<>();
            for (ElementData elementData : elementDataList) {
                Future<CrawlData> future = virtualExecutor.submit(() -> processSeleniumElementData(website, elementData));
                futures.add(future);
            }

            for (Future<CrawlData> future : futures) {
                try {
                    CrawlData data = future.get();
                    if (data != null) {
                        results.add(data);
                    }
                } catch (Exception e) {
                    log.warn(e.getMessage());
                }
            }
        } finally {
            driver.quit();
        }
        return results;
    }
    private static class ElementData {
        final String text;
        final String innerHTML;
        final String href;

        ElementData(String text, String innerHTML, String href) {
            this.text = text;
            this.innerHTML = innerHTML;
            this.href = href;
        }
    }

    private CrawlData processSeleniumElementData(Website website, ElementData elementData) {
        CrawlData data = new CrawlData();
        data.setWebsite(website);
        data.setTitle(elementData.text);
        data.setContent(elementData.innerHTML);
        data.setSourceUrl(elementData.href);

        String normalizedUrl = normalizeUrl(elementData.href);
        data.setContentHash(generateHash(elementData.text, normalizedUrl, elementData.innerHTML));

        return data;
    }

    private String normalizeUrl(String url) {
        if (url == null || url.isEmpty()) {
            return "";
        }

        try {
            if (url.contains("amazon.com")) {
                Pattern amazonPattern = Pattern.compile("https?://[^/]*amazon\\.[^/]*/(?:dp|gp/product)/([A-Z0-9]{10})");
                Matcher matcher = amazonPattern.matcher(url);
                if (matcher.find()) {
                    return "https://amazon.com/dp/" + matcher.group(1);
                }
            }

            URI uri = new URI(url);
            String baseUrl = uri.getScheme() + "://" + uri.getHost() + uri.getPath();

            String query = uri.getQuery();
            if (query != null) {
                String[] params = query.split("&");
                StringBuilder cleanQuery = new StringBuilder();

                for (String param : params) {
                    String[] keyValue = param.split("=", 2);
                    if (keyValue.length == 2) {
                        String key = keyValue[0].toLowerCase();

                        if (!isTrackingParameter(key)) {
                            if (cleanQuery.length() > 0) {
                                cleanQuery.append("&");
                            }
                            cleanQuery.append(param);
                        }
                    }
                }

                if (cleanQuery.length() > 0) {
                    baseUrl += "?" + cleanQuery.toString();
                }
            }

            return baseUrl;

        } catch (Exception e) {
            log.warn("Failed to normalize URL: {}", url, e);
            return url;
        }
    }

    private boolean isTrackingParameter(String param) {
        return param.equals("ref") || param.equals("dib") || param.equals("dib_tag") ||
                param.equals("qid") || param.equals("sr") || param.equals("utm_source") ||
                param.equals("utm_medium") || param.equals("utm_campaign") ||
                param.equals("utm_content") || param.equals("utm_term") ||
                param.equals("gclid") || param.equals("fbclid") ||
                param.equals("_ga") || param.equals("_gac");
    }

    private String generateHash(String title, String sourceUrl, String content) {
        try {
            String combined = (sourceUrl != null ? sourceUrl : "") +
                    (title != null ? title : "") +
                    (content != null ? content : "");

            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(combined.getBytes());
            StringBuilder hexString = new StringBuilder();
            for (byte b : hash) {
                String hex = Integer.toHexString(0xff & b);
                if (hex.length() == 1) {
                    hexString.append('0');
                }
                hexString.append(hex);
            }
            return hexString.toString();
        } catch (Exception e) {
            throw new CrawlingException("Failed to generate hash", e);
        }
    }

}

