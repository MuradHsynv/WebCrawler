
package com.webcrawler.repository;

import com.webcrawler.entity.CrawlData;
import com.webcrawler.entity.Website;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CrawlDataRepository extends JpaRepository<CrawlData, Long> {

    Page<CrawlData> findByWebsiteOrderByCrawledAtDesc(Website website, Pageable pageable);

    Optional<CrawlData> findByContentHash(String contentHash);

    @Query("SELECT cd FROM CrawlData cd WHERE cd.website = :website AND cd.crawledAt >= :since")
    List<CrawlData> findRecentDataForWebsite(Website website, LocalDateTime since);

    @Query("SELECT cd FROM CrawlData cd WHERE cd.isNew = true ORDER BY cd.crawledAt DESC")
    List<CrawlData> findNewItems(Pageable pageable);

    void deleteByWebsiteAndCrawledAtBefore(Website website, LocalDateTime cutoff);

    Optional<CrawlData> findBySourceUrl(String sourceUrl);
}