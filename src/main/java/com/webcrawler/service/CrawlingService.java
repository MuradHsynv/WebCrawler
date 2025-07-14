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
import org.openqa.selenium.support.ui.WebDriverWait;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.MessageDigest;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.stream.Collectors;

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
        List<CrawlData> results = new ArrayList<>();

        Document doc = Jsoup.connect(website.getUrl())
                .userAgent(website.getUserAgent() != null ?
                        website.getUserAgent() :
                        "Mozilla/5.0 (compatible; WebCrawler/1.0)")
                .timeout(30000)
                .get();

        Elements elements = doc.select(website.getCssSelector());

        for (Element element : elements) {
            CrawlData data = new CrawlData();
            data.setWebsite(website);
            data.setTitle(element.text());
            data.setContent(element.html());
            data.setSourceUrl(element.absUrl("href"));
            data.setContentHash(generateHash(element.text() + element.html()));
            results.add(data);
        }

        return results;
    }

    private List<CrawlData> crawlWithSelenium(Website website) throws Exception {
        List<CrawlData> results = new ArrayList<>();

        ChromeOptions options = new ChromeOptions();
        options.addArguments("--headless");
        options.addArguments("--no-sandbox");
        options.addArguments("--disable-dev-shm-usage");
        options.addArguments("--disable-gpu");
        options.addArguments("--window-size=1920,1080");

        WebDriver driver = new ChromeDriver(options);

        try {
            driver.get(website.getUrl());

            Thread.sleep(2000);

            List<WebElement> elements = driver.findElements(By.cssSelector(website.getCssSelector()));

            for (WebElement element : elements) {
                CrawlData data = new CrawlData();
                data.setWebsite(website);
                data.setTitle(element.getText());
                data.setContent(element.getAttribute("innerHTML"));

                String href = element.getAttribute("href");
                if (href != null && !href.isEmpty()) {
                    data.setSourceUrl(href);
                }

                data.setContentHash(generateHash(element.getText() + element.getAttribute("innerHTML")));
                results.add(data);
            }

        } finally {
            driver.quit();
        }

        return results;
    }

    private String generateHash(String content) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(content.getBytes());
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