package com.webcrawler.repository;

import com.webcrawler.entity.CrawlJob;
import com.webcrawler.entity.Website;
import com.webcrawler.enums.CrawlStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface CrawlJobRepository extends JpaRepository<CrawlJob, Long> {

    Page<CrawlJob> findByWebsiteOrderByCreatedAtDesc(Website website, Pageable pageable);

    List<CrawlJob> findByStatus(CrawlStatus status);

    @Query("SELECT cj FROM CrawlJob cj WHERE cj.status = 'RUNNING' AND cj.startedAt < :threshold")
    List<CrawlJob> findStaleRunningJobs(LocalDateTime threshold);
}