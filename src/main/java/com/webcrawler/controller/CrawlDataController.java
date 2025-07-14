package com.webcrawler.controller;

import com.webcrawler.dto.CrawlDataDto;
import com.webcrawler.service.CrawlDataService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;

@RestController
@RequestMapping("/api/v1/crawl-data")
@RequiredArgsConstructor
public class CrawlDataController {

    private final CrawlDataService crawlDataService;

    @GetMapping
    public ResponseEntity<Page<CrawlDataDto>> getAllCrawlData(Pageable pageable) {
        Page<CrawlDataDto> data = crawlDataService.getAllCrawlData(pageable);
        return ResponseEntity.ok(data);
    }

    @GetMapping("/{id}")
    public ResponseEntity<CrawlDataDto> getCrawlDataById(@PathVariable Long id) {
        CrawlDataDto data = crawlDataService.getCrawlDataById(id);
        return ResponseEntity.ok(data);
    }

    @GetMapping("/website/{websiteId}")
    public ResponseEntity<Page<CrawlDataDto>> getCrawlDataByWebsite(
            @PathVariable Long websiteId,
            Pageable pageable) {
        Page<CrawlDataDto> data = crawlDataService.getCrawlDataByWebsite(websiteId, pageable);
        return ResponseEntity.ok(data);
    }

    @GetMapping("/new")
    public ResponseEntity<List<CrawlDataDto>> getNewItems(
            @RequestParam(defaultValue = "20") int limit) {
        List<CrawlDataDto> newItems = crawlDataService.getNewItems(limit);
        return ResponseEntity.ok(newItems);
    }

    @GetMapping("/recent")
    public ResponseEntity<List<CrawlDataDto>> getRecentData(
            @RequestParam Long websiteId,
            @RequestParam(required = false) String since) {
        LocalDateTime sinceDate = since != null ? LocalDateTime.parse(since) : LocalDateTime.now().minusHours(24);
        List<CrawlDataDto> recentData = crawlDataService.getRecentDataForWebsite(websiteId, sinceDate);
        return ResponseEntity.ok(recentData);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteCrawlData(@PathVariable Long id) {
        crawlDataService.deleteCrawlData(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/cleanup")
    public ResponseEntity<String> cleanupOldData(
            @RequestParam Long websiteId,
            @RequestParam int daysToKeep) {
        int deletedCount = crawlDataService.cleanupOldData(websiteId, daysToKeep);
        return ResponseEntity.ok("Deleted " + deletedCount + " old records");
    }
}