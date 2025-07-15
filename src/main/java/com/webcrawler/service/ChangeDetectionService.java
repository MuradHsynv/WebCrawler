package com.webcrawler.service;

import com.webcrawler.entity.CrawlData;
import com.webcrawler.repository.CrawlDataRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import java.util.*;

@Service
@RequiredArgsConstructor
@Slf4j
public class ChangeDetectionService {

    private final CrawlDataRepository crawlDataRepository;

    public boolean isNewOrChanged(CrawlData newData) {
        if (newData.getSourceUrl() != null) {
            Optional<CrawlData> existingByUrl = crawlDataRepository.findBySourceUrl(newData.getSourceUrl());
            if (existingByUrl.isPresent()) {
                return false;
            }
        }

        Optional<CrawlData> existing = crawlDataRepository.findByContentHash(newData.getContentHash());
        return existing.isEmpty();
    }

}