package com.webcrawler.controller;

import com.webcrawler.dto.CrawlJobDto;
import com.webcrawler.service.MonitoringService;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/monitoring")
@RequiredArgsConstructor
public class MonitoringController {

    private final MonitoringService monitoringService;

    @GetMapping("/jobs")
    public ResponseEntity<Page<CrawlJobDto>> getAllJobs(Pageable pageable) {
        Page<CrawlJobDto> jobs = monitoringService.getAllJobs(pageable);
        return ResponseEntity.ok(jobs);
    }

    @GetMapping("/jobs/website/{websiteId}")
    public ResponseEntity<Page<CrawlJobDto>> getJobsByWebsite(
            @PathVariable Long websiteId,
            Pageable pageable) {
        Page<CrawlJobDto> jobs = monitoringService.getJobsByWebsite(websiteId, pageable);
        return ResponseEntity.ok(jobs);
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getSystemStats() {
        Map<String, Object> stats = monitoringService.getSystemStats();
        return ResponseEntity.ok(stats);
    }

    @GetMapping("/health")
    public ResponseEntity<Map<String, Object>> getHealthStatus() {
        Map<String, Object> health = monitoringService.getHealthStatus();
        return ResponseEntity.ok(health);
    }

    @PostMapping("/start-monitoring")
    public ResponseEntity<String> startMonitoring() {
        monitoringService.startGlobalMonitoring();
        return ResponseEntity.ok("Global monitoring started");
    }

    @PostMapping("/stop-monitoring")
    public ResponseEntity<String> stopMonitoring() {
        monitoringService.stopGlobalMonitoring();
        return ResponseEntity.ok("Global monitoring stopped");
    }

    @GetMapping("/monitoring-status")
    public ResponseEntity<Map<String, Object>> getMonitoringStatus() {
        Map<String, Object> status = monitoringService.getMonitoringStatus();
        return ResponseEntity.ok(status);
    }
}