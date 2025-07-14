package com.webcrawler.dto;

import com.webcrawler.enums.CrawlStatus;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrawlJobDto {

    private Long id;
    private Long websiteId;
    private String websiteName;
    private String websiteUrl;
    private CrawlStatus status;
    private LocalDateTime startedAt;
    private LocalDateTime completedAt;
    private Integer itemsFound;
    private Integer newItems;
    private String errorMessage;
    private Long executionTimeMs;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}