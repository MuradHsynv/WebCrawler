package com.webcrawler.scheduler;

import com.webcrawler.entity.Website;
import com.webcrawler.enums.WebsiteStatus;
import com.webcrawler.repository.WebsiteRepository;
import com.webcrawler.service.CrawlingService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@RequiredArgsConstructor
@Slf4j
@ConditionalOnProperty(name = "webcrawler.scheduling.enabled", havingValue = "true", matchIfMissing = true)
public class CrawlScheduler {

    private final WebsiteRepository websiteRepository;
    private final CrawlingService crawlingService;

    @Scheduled(cron = "${webcrawler.scheduling.crawl-interval:0 */5 * * * *}")
    public void scheduledCrawl() {
        log.debug("Starting scheduled crawl check");

        try {
            List<Website> websites = websiteRepository.findByStatus(WebsiteStatus.ACTIVE);

            for (Website website : websites) {
                if (isDueForCrawling(website)) {
                    log.info("Triggering scheduled crawl for website: {}", website.getUrl());
                    crawlingService.crawlWebsiteAsync(website);
                }
            }

        } catch (Exception e) {
            log.error("Error during scheduled crawl", e);
        }
    }

    private boolean isDueForCrawling(Website website) {
        if (website.getLastCrawlTime() == null) {
            return true;
        }

        LocalDateTime nextCrawlTime = website.getLastCrawlTime()
                .plusSeconds(website.getCrawlIntervalSeconds());

        return LocalDateTime.now().isAfter(nextCrawlTime);
    }

    @Scheduled(fixedRate = 3600000)
    public void cleanupStaleJobs() {
        log.debug("Starting cleanup of stale jobs");

        try {
            LocalDateTime staleThreshold = LocalDateTime.now().minusHours(2);
        } catch (Exception e) {
            log.error("Error during stale job cleanup", e);
        }
    }
}
