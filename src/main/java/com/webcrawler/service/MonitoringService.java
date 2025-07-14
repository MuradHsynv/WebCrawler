package com.webcrawler.service;

import com.webcrawler.dto.CrawlJobDto;
import com.webcrawler.entity.CrawlJob;
import com.webcrawler.entity.Website;
import com.webcrawler.enums.CrawlStatus;
import com.webcrawler.repository.CrawlDataRepository;
import com.webcrawler.repository.CrawlJobRepository;
import com.webcrawler.repository.WebsiteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicBoolean;

@Service
@RequiredArgsConstructor
@Slf4j
public class MonitoringService {

    private final CrawlJobRepository crawlJobRepository;
    private final WebsiteRepository websiteRepository;
    private final CrawlDataRepository crawlDataRepository;
    private final AtomicBoolean globalMonitoringActive = new AtomicBoolean(false);

    public Page<CrawlJobDto> getAllJobs(Pageable pageable) {
        Page<CrawlJob> jobs = crawlJobRepository.findAll(pageable);
        return jobs.map(this::convertToDto);
    }

    public Page<CrawlJobDto> getJobsByWebsite(Long websiteId, Pageable pageable) {
        Website website = websiteRepository.findById(websiteId)
                .orElseThrow(() -> new RuntimeException("Website not found"));

        Page<CrawlJob> jobs = crawlJobRepository.findByWebsiteOrderByCreatedAtDesc(website, pageable);
        return jobs.map(this::convertToDto);
    }

    public Map<String, Object> getSystemStats() {
        Map<String, Object> stats = new HashMap<>();

        long totalWebsites = websiteRepository.count();
        long activeWebsites = websiteRepository.findByStatus(com.webcrawler.enums.WebsiteStatus.ACTIVE).size();

        long totalJobs = crawlJobRepository.count();
        long runningJobs = crawlJobRepository.findByStatus(CrawlStatus.RUNNING).size();
        long completedJobs = crawlJobRepository.findByStatus(CrawlStatus.COMPLETED).size();
        long failedJobs = crawlJobRepository.findByStatus(CrawlStatus.FAILED).size();

        long totalCrawlData = crawlDataRepository.count();

        stats.put("websites", Map.of(
                "total", totalWebsites,
                "active", activeWebsites,
                "inactive", totalWebsites - activeWebsites
        ));

        stats.put("jobs", Map.of(
                "total", totalJobs,
                "running", runningJobs,
                "completed", completedJobs,
                "failed", failedJobs
        ));

        stats.put("data", Map.of(
                "totalRecords", totalCrawlData
        ));

        stats.put("system", Map.of(
                "monitoringActive", globalMonitoringActive.get(),
                "lastUpdate", LocalDateTime.now()
        ));

        return stats;
    }

    public Map<String, Object> getHealthStatus() {
        Map<String, Object> health = new HashMap<>();

        boolean isHealthy = true;
        StringBuilder healthMessage = new StringBuilder();

        LocalDateTime staleThreshold = LocalDateTime.now().minusMinutes(30);
        long staleJobs = crawlJobRepository.findStaleRunningJobs(staleThreshold).size();

        if (staleJobs > 0) {
            isHealthy = false;
            healthMessage.append("Found ").append(staleJobs).append(" stale running jobs. ");
        }

        try {
            websiteRepository.count();
        } catch (Exception e) {
            isHealthy = false;
            healthMessage.append("Database connectivity issue. ");
        }

        health.put("status", isHealthy ? "UP" : "DOWN");
        health.put("message", healthMessage.length() > 0 ? healthMessage.toString() : "System is healthy");
        health.put("timestamp", LocalDateTime.now());
        health.put("staleJobs", staleJobs);

        return health;
    }

    public void startGlobalMonitoring() {
        globalMonitoringActive.set(true);
        log.info("Global monitoring started");
    }

    public void stopGlobalMonitoring() {
        globalMonitoringActive.set(false);
        log.info("Global monitoring stopped");
    }

    public Map<String, Object> getMonitoringStatus() {
        Map<String, Object> status = new HashMap<>();
        status.put("active", globalMonitoringActive.get());
        status.put("timestamp", LocalDateTime.now());
        return status;
    }

    private CrawlJobDto convertToDto(CrawlJob job) {
        CrawlJobDto dto = new CrawlJobDto();
        dto.setId(job.getId());
        dto.setWebsiteId(job.getWebsite().getId());
        dto.setWebsiteName(job.getWebsite().getName());
        dto.setWebsiteUrl(job.getWebsite().getUrl());
        dto.setStatus(job.getStatus());
        dto.setStartedAt(job.getStartedAt());
        dto.setCompletedAt(job.getCompletedAt());
        dto.setItemsFound(job.getItemsFound());
        dto.setNewItems(job.getNewItems());
        dto.setErrorMessage(job.getErrorMessage());
        dto.setExecutionTimeMs(job.getExecutionTimeMs());
        dto.setCreatedAt(job.getCreatedAt());
        dto.setUpdatedAt(job.getUpdatedAt());
        return dto;
    }
}