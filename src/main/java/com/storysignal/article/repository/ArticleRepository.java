package com.storysignal.article.repository;

import com.storysignal.article.entity.Article;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ArticleRepository extends JpaRepository<Article, UUID> {

    Optional<Article> findByUrl(String url);

    Page<Article> findAllByOrderByPublishedAtDesc(Pageable pageable);

    List<Article> findAllByPublishedAtAfter(Instant cutoff);

    List<Article> findAllByStatusAndPublishedAtAfter(String status, Instant cutoff);

    long countByStatusAndPublishedAtAfter(String status, Instant cutoff);
}
