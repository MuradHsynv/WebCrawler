package com.webcrawler.service;

import com.sun.net.httpserver.HttpServer;
import com.webcrawler.entity.CrawlJob;
import com.webcrawler.entity.Website;
import com.webcrawler.enums.CrawlStatus;
import com.webcrawler.enums.WebsiteStatus;
import com.webcrawler.repository.WebsiteRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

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
    void testCrawlWebsite() throws IOException {
        // Serve the page locally so the test does not depend on the internet
        HttpServer server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        server.createContext("/", exchange -> {
            byte[] page = "<html><body><h1>Example Domain</h1></body></html>".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/html");
            exchange.sendResponseHeaders(200, page.length);
            exchange.getResponseBody().write(page);
            exchange.close();
        });
        server.start();

        Website website = new Website();
        website.setUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/");
        website.setName("Example Website");
        website.setCssSelector("h1");
        website.setCrawlIntervalSeconds(300);
        website.setStatus(WebsiteStatus.ACTIVE);
        website = websiteRepository.save(website);

        try {
            CrawlJob job = crawlingService.crawlWebsite(website);

            assertEquals(CrawlStatus.COMPLETED, job.getStatus(), job.getErrorMessage());
            assertEquals(1, job.getItemsFound());
        } finally {
            server.stop(0);
        }

        Website updated = websiteRepository.findById(website.getId()).orElse(null);
        assertNotNull(updated);
        assertNotNull(updated.getLastCrawlTime());
    }
}