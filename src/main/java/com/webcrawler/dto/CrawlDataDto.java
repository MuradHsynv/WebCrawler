package com.webcrawler.dto;

import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrawlDataDto {

    private Long id;
    private Long websiteId;
    private String websiteName;
    private String websiteUrl;
    private String title;
    private String sourceUrl;
    private String content;
    private String contentHash;
    private String metadata;
    private Boolean isNew;
    private LocalDateTime crawledAt;
    private LocalDateTime expiresAt;
}
