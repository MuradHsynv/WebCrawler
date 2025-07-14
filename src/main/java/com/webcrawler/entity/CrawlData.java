package com.webcrawler.entity;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

@Entity
@Table(name = "crawl_data")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CrawlData {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "website_id", nullable = false)
    private Website website;

    @Column(nullable = false)
    private String title;

    @Column(name = "source_url")
    private String sourceUrl;

    @Column(columnDefinition = "TEXT")
    private String content;

    @Column(name = "content_hash", nullable = false, unique = true)
    private String contentHash;

    @Column(columnDefinition = "TEXT")
    private String metadata;

    @Column(name = "is_new")
    private Boolean isNew = true;

    @CreationTimestamp
    @Column(name = "crawled_at")
    private LocalDateTime crawledAt;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;
}