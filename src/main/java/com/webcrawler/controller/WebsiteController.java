package com.webcrawler.controller;

import com.webcrawler.dto.WebsiteDto;
import com.webcrawler.entity.Website;
import com.webcrawler.service.WebsiteService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/websites")
@RequiredArgsConstructor
public class WebsiteController {

    private final WebsiteService websiteService;

    @GetMapping
    public ResponseEntity<Page<WebsiteDto>> getAllWebsites(Pageable pageable) {
        Page<WebsiteDto> websites = websiteService.getAllWebsites(pageable);
        return ResponseEntity.ok(websites);
    }

    @GetMapping("/{id}")
    public ResponseEntity<WebsiteDto> getWebsiteById(@PathVariable Long id) {
        WebsiteDto website = websiteService.getWebsiteById(id);
        return ResponseEntity.ok(website);
    }

    @PostMapping
    public ResponseEntity<WebsiteDto> createWebsite(@Valid @RequestBody WebsiteDto websiteDto) {
        WebsiteDto created = websiteService.createWebsite(websiteDto);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @PutMapping("/{id}")
    public ResponseEntity<WebsiteDto> updateWebsite(
            @PathVariable Long id,
            @Valid @RequestBody WebsiteDto websiteDto) {
        WebsiteDto updated = websiteService.updateWebsite(id, websiteDto);
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteWebsite(@PathVariable Long id) {
        websiteService.deleteWebsite(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/crawl")
    public ResponseEntity<String> triggerCrawl(@PathVariable Long id) {
        websiteService.triggerCrawl(id);
        return ResponseEntity.ok("Crawl triggered for website ID: " + id);
    }

    @PutMapping("/{id}/status")
    public ResponseEntity<WebsiteDto> updateWebsiteStatus(
            @PathVariable Long id,
            @RequestParam String status) {
        WebsiteDto updated = websiteService.updateWebsiteStatus(id, status);
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/active")
    public ResponseEntity<List<WebsiteDto>> getActiveWebsites() {
        List<WebsiteDto> activeWebsites = websiteService.getActiveWebsites();
        return ResponseEntity.ok(activeWebsites);
    }
}