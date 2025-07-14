package com.webcrawler.service;

import com.webcrawler.entity.Website;
import com.webcrawler.enums.WebsiteStatus;
import com.webcrawler.repository.WebsiteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CrawlingServiceTest {

    @Autowired
    private CrawlingService crawlingService;

    @Autowired
    private WebsiteRepository websiteRepository;

    @Test
    void testCrawlWebsite() {
        Website website = new Website();
        website.setUrl("https://example.com");
        website.setName("Example Website");
        website.setCssSelector("h1");
        website.setCrawlIntervalSeconds(300);
        website.setStatus(WebsiteStatus.ACTIVE);
        website = websiteRepository.save(website);

        Website finalWebsite = website;
        assertDoesNotThrow(() -> {
            crawlingService.crawlWebsite(finalWebsite);
        });

        Website updated = websiteRepository.findById(website.getId()).orElse(null);
        assertNotNull(updated);
        assertNotNull(updated.getLastCrawlTime());
    }
}