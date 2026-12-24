package com.pulseurl.repository;

import com.pulseurl.entity.ShortUrl;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.Optional;

public interface ShortUrlRepository extends JpaRepository<ShortUrl, Long> {

    Optional<ShortUrl> findByShortCode(String shortCode);

    boolean existsByShortCode(String shortCode);

    Page<ShortUrl> findByUserIdOrderByCreatedAtDesc(Long userId, Pageable pageable);

    @Query("""
            SELECT s FROM ShortUrl s
            WHERE s.user.id = :userId
              AND (LOWER(s.shortCode) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(s.originalUrl) LIKE LOWER(CONCAT('%', :query, '%'))
                OR LOWER(COALESCE(s.title, '')) LIKE LOWER(CONCAT('%', :query, '%')))
            ORDER BY s.createdAt DESC
            """)
    Page<ShortUrl> searchByUser(@Param("userId") Long userId, @Param("query") String query, Pageable pageable);

    @Modifying
    @Query("UPDATE ShortUrl s SET s.clickCount = s.clickCount + 1 WHERE s.id = :id")
    void incrementClickCount(@Param("id") Long id);

    @Modifying
    @Query("UPDATE ShortUrl s SET s.active = false WHERE s.active = true AND s.expiresAt IS NOT NULL AND s.expiresAt < :now")
    int deactivateExpiredUrls(@Param("now") Instant now);
}
