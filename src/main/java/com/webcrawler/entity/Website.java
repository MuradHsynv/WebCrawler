package com.webcrawler.entity;

import com.webcrawler.enums.WebsiteStatus;
import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table(name = "websites")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Website {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String url;

    @Column(nullable = false)
    private String name;

    @Column(name = "css_selector", nullable = false)
    private String cssSelector;

    @Column(name = "crawl_interval_seconds", nullable = false)
    private Integer crawlIntervalSeconds;

    @Enumerated(EnumType.STRING)
    private WebsiteStatus status = WebsiteStatus.ACTIVE;

    @Column(name = "last_crawl_time")
    private LocalDateTime lastCrawlTime;

    @Column(name = "last_success_time")
    private LocalDateTime lastSuccessTime;

    @Column(name = "failure_count")
    private Integer failureCount = 0;

    @Column(name = "user_agent")
    private String userAgent;

    @Column(name = "headers", columnDefinition = "TEXT")
    private String headers;

    @CreationTimestamp
    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @OneToMany(mappedBy = "website", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CrawlData> crawlData;

    @OneToMany(mappedBy = "website", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    private List<CrawlJob> crawlJobs;
}
