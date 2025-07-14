package com.webcrawler.repository;

import com.webcrawler.entity.Website;
import com.webcrawler.enums.WebsiteStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Repository
public interface WebsiteRepository extends JpaRepository<Website, Long> {

    List<Website> findByStatus(WebsiteStatus status);

    Optional<Website> findByUrl(String url);

}
