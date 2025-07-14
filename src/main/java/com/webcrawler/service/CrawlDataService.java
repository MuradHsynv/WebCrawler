package com.webcrawler.service;

import com.webcrawler.dto.CrawlDataDto;
import com.webcrawler.entity.CrawlData;
import com.webcrawler.entity.Website;
import com.webcrawler.exception.ResourceNotFoundException;
import com.webcrawler.repository.CrawlDataRepository;
import com.webcrawler.repository.WebsiteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class CrawlDataService {

    private final CrawlDataRepository crawlDataRepository;
    private final WebsiteRepository websiteRepository;

    public Page<CrawlDataDto> getAllCrawlData(Pageable pageable) {
        Page<CrawlData> data = crawlDataRepository.findAll(pageable);
        return data.map(this::convertToDto);
    }

    public CrawlDataDto getCrawlDataById(Long id) {
        CrawlData data = crawlDataRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crawl data not found with id: " + id));
        return convertToDto(data);
    }

    public Page<CrawlDataDto> getCrawlDataByWebsite(Long websiteId, Pageable pageable) {
        Website website = websiteRepository.findById(websiteId)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + websiteId));

        Page<CrawlData> data = crawlDataRepository.findByWebsiteOrderByCrawledAtDesc(website, pageable);
        return data.map(this::convertToDto);
    }

    public List<CrawlDataDto> getNewItems(int limit) {
        Pageable pageable = PageRequest.of(0, limit);
        List<CrawlData> newItems = crawlDataRepository.findNewItems(pageable);
        return newItems.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    public List<CrawlDataDto> getRecentDataForWebsite(Long websiteId, LocalDateTime since) {
        Website website = websiteRepository.findById(websiteId)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + websiteId));

        List<CrawlData> recentData = crawlDataRepository.findRecentDataForWebsite(website, since);
        return recentData.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public void deleteCrawlData(Long id) {
        CrawlData data = crawlDataRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Crawl data not found with id: " + id));

        crawlDataRepository.delete(data);
        log.info("Deleted crawl data with id: {}", id);
    }

    @Transactional
    public int cleanupOldData(Long websiteId, int daysToKeep) {
        Website website = websiteRepository.findById(websiteId)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + websiteId));

        LocalDateTime cutoffDate = LocalDateTime.now().minusDays(daysToKeep);

        List<CrawlData> oldData = crawlDataRepository.findRecentDataForWebsite(website, cutoffDate);
        int countToDelete = oldData.size();

        crawlDataRepository.deleteByWebsiteAndCrawledAtBefore(website, cutoffDate);

        log.info("Cleaned up {} old records for website: {}", countToDelete, website.getUrl());
        return countToDelete;
    }

    private CrawlDataDto convertToDto(CrawlData data) {
        CrawlDataDto dto = new CrawlDataDto();
        dto.setId(data.getId());
        dto.setWebsiteId(data.getWebsite().getId());
        dto.setWebsiteName(data.getWebsite().getName());
        dto.setWebsiteUrl(data.getWebsite().getUrl());
        dto.setTitle(data.getTitle());
        dto.setSourceUrl(data.getSourceUrl());
        dto.setContent(data.getContent());
        dto.setContentHash(data.getContentHash());
        dto.setMetadata(data.getMetadata());
        dto.setIsNew(data.getIsNew());
        dto.setCrawledAt(data.getCrawledAt());
        dto.setExpiresAt(data.getExpiresAt());
        return dto;
    }
}
