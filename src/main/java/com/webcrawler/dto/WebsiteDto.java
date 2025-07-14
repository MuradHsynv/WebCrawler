package com.webcrawler.dto;

import com.webcrawler.enums.WebsiteStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Min;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class WebsiteDto {

    private Long id;

    @NotBlank(message = "URL is required")
    private String url;

    @NotBlank(message = "Name is required")
    private String name;

    @NotBlank(message = "CSS selector is required")
    private String cssSelector;

    @NotNull(message = "Crawl interval is required")
    @Min(value = 30, message = "Crawl interval must be at least 30 seconds")
    private Integer crawlIntervalSeconds;

    private WebsiteStatus status;
    private LocalDateTime lastCrawlTime;
    private LocalDateTime lastSuccessTime;
    private Integer failureCount;
    private String userAgent;
    private String headers;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    // Statistics
    private Long totalCrawlCount;
    private Long totalDataCount;
    private Double averageExecutionTime;
}