package com.webcrawler.service;

import com.webcrawler.dto.WebsiteDto;
import com.webcrawler.entity.Website;
import com.webcrawler.enums.WebsiteStatus;
import com.webcrawler.exception.ResourceNotFoundException;
import com.webcrawler.repository.WebsiteRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Slf4j
public class WebsiteService {

    private final WebsiteRepository websiteRepository;
    private final CrawlingService crawlingService;

    public Page<WebsiteDto> getAllWebsites(Pageable pageable) {
        Page<Website> websites = websiteRepository.findAll(pageable);
        return websites.map(this::convertToDto);
    }

    public WebsiteDto getWebsiteById(Long id) {
        Website website = websiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + id));
        return convertToDto(website);
    }

    @Transactional
    public WebsiteDto createWebsite(WebsiteDto websiteDto) {
        if (websiteRepository.findByUrl(websiteDto.getUrl()).isPresent()) {
            throw new IllegalArgumentException("Website with this URL already exists");
        }

        Website website = convertToEntity(websiteDto);
        website.setStatus(WebsiteStatus.ACTIVE);
        website = websiteRepository.save(website);

        log.info("Created new website: {} with ID: {}", website.getUrl(), website.getId());
        return convertToDto(website);
    }

    @Transactional
    public WebsiteDto updateWebsite(Long id, WebsiteDto websiteDto) {
        Website existingWebsite = websiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + id));

        existingWebsite.setName(websiteDto.getName());
        existingWebsite.setUrl(websiteDto.getUrl());
        existingWebsite.setCssSelector(websiteDto.getCssSelector());
        existingWebsite.setCrawlIntervalSeconds(websiteDto.getCrawlIntervalSeconds());
        existingWebsite.setUserAgent(websiteDto.getUserAgent());
        existingWebsite.setHeaders(websiteDto.getHeaders());

        if (websiteDto.getStatus() != null) {
            existingWebsite.setStatus(websiteDto.getStatus());
        }

        Website updated = websiteRepository.save(existingWebsite);

        log.info("Updated website: {} with ID: {}", updated.getUrl(), updated.getId());
        return convertToDto(updated);
    }

    @Transactional
    public void deleteWebsite(Long id) {
        Website website = websiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + id));

        websiteRepository.delete(website);

        log.info("Deleted website: {} with ID: {}", website.getUrl(), website.getId());
    }

    public void triggerCrawl(Long id) {
        Website website = websiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + id));

        crawlingService.crawlWebsiteAsync(website);
        log.info("Triggered crawl for website: {}", website.getUrl());
    }

    @Transactional
    public WebsiteDto updateWebsiteStatus(Long id, String status) {
        Website website = websiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Website not found with id: " + id));

        WebsiteStatus newStatus = WebsiteStatus.valueOf(status.toUpperCase());
        website.setStatus(newStatus);
        website = websiteRepository.save(website);

        log.info("Updated website status: {} to {}", website.getUrl(), newStatus);
        return convertToDto(website);
    }

    public List<WebsiteDto> getActiveWebsites() {
        List<Website> activeWebsites = websiteRepository.findByStatus(WebsiteStatus.ACTIVE);
        return activeWebsites.stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());
    }

    private WebsiteDto convertToDto(Website website) {
        WebsiteDto dto = new WebsiteDto();
        dto.setId(website.getId());
        dto.setUrl(website.getUrl());
        dto.setName(website.getName());
        dto.setCssSelector(website.getCssSelector());
        dto.setCrawlIntervalSeconds(website.getCrawlIntervalSeconds());
        dto.setStatus(website.getStatus());
        dto.setLastCrawlTime(website.getLastCrawlTime());
        dto.setLastSuccessTime(website.getLastSuccessTime());
        dto.setFailureCount(website.getFailureCount());
        dto.setUserAgent(website.getUserAgent());
        dto.setHeaders(website.getHeaders());
        dto.setCreatedAt(website.getCreatedAt());
        dto.setUpdatedAt(website.getUpdatedAt());
        return dto;
    }

    private Website convertToEntity(WebsiteDto dto) {
        Website website = new Website();
        website.setUrl(dto.getUrl());
        website.setName(dto.getName());
        website.setCssSelector(dto.getCssSelector());
        website.setCrawlIntervalSeconds(dto.getCrawlIntervalSeconds());
        website.setUserAgent(dto.getUserAgent());
        website.setHeaders(dto.getHeaders());
        return website;
    }
}