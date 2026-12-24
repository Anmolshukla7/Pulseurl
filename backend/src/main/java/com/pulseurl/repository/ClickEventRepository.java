package com.pulseurl.repository;

import com.pulseurl.entity.ClickEvent;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDate;
import java.util.List;

public interface ClickEventRepository extends JpaRepository<ClickEvent, Long> {

    long countByShortUrlId(Long shortUrlId);

    @Query("""
            SELECT c.clickDate, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId AND c.clickDate >= :since
            GROUP BY c.clickDate
            ORDER BY c.clickDate ASC
            """)
    List<Object[]> countDailyClicks(@Param("shortUrlId") Long shortUrlId, @Param("since") LocalDate since);

    @Query("""
            SELECT c.browser, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
            GROUP BY c.browser
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByBrowser(@Param("shortUrlId") Long shortUrlId);

    @Query("""
            SELECT c.os, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
            GROUP BY c.os
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByOs(@Param("shortUrlId") Long shortUrlId);

    @Query("""
            SELECT c.deviceType, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
            GROUP BY c.deviceType
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByDeviceType(@Param("shortUrlId") Long shortUrlId);

    @Query("""
            SELECT c.referer, COUNT(c)
            FROM ClickEvent c
            WHERE c.shortUrl.id = :shortUrlId
            GROUP BY c.referer
            ORDER BY COUNT(c) DESC
            """)
    List<Object[]> countByReferer(@Param("shortUrlId") Long shortUrlId);

    List<ClickEvent> findTop10ByShortUrlIdOrderByClickedAtDesc(Long shortUrlId);

    void deleteByShortUrlId(Long shortUrlId);
}
