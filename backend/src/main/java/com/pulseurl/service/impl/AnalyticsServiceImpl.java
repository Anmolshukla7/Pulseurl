package com.pulseurl.service.impl;

import com.pulseurl.dto.response.AnalyticsResponse;
import com.pulseurl.dto.response.AnalyticsResponse.BreakdownStat;
import com.pulseurl.dto.response.AnalyticsResponse.DailyClickStat;
import com.pulseurl.dto.response.AnalyticsResponse.RecentClickStat;
import com.pulseurl.entity.ClickEvent;
import com.pulseurl.entity.ShortUrl;
import com.pulseurl.exception.ForbiddenException;
import com.pulseurl.exception.ResourceNotFoundException;
import com.pulseurl.repository.ClickEventRepository;
import com.pulseurl.repository.ShortUrlRepository;
import com.pulseurl.service.AnalyticsService;
import com.pulseurl.util.UserAgentParser;
import com.pulseurl.util.UserAgentParser.ParsedAgent;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Slf4j
@Service
@RequiredArgsConstructor
public class AnalyticsServiceImpl implements AnalyticsService {

    private final ShortUrlRepository shortUrlRepository;
    private final ClickEventRepository clickEventRepository;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Async
    @Override
    @Transactional
    public void recordClick(Long shortUrlId, String userAgent, String referer, String ipAddress) {
        try {
            ShortUrl shortUrl = shortUrlRepository.findById(shortUrlId).orElse(null);
            if (shortUrl == null) {
                return;
            }
            ParsedAgent parsed = UserAgentParser.parse(userAgent);
            String cleanReferer = UserAgentParser.normalizeReferer(referer);

            ClickEvent event = ClickEvent.builder()
                    .shortUrl(shortUrl)
                    .browser(parsed.browser())
                    .os(parsed.os())
                    .deviceType(parsed.deviceType())
                    .referer(cleanReferer)
                    .ipAddress(ipAddress)
                    .clickDate(LocalDate.now(ZoneOffset.UTC))
                    .build();

            clickEventRepository.save(event);
            shortUrlRepository.incrementClickCount(shortUrlId);
        } catch (Exception ex) {
            log.error("Failed to record async click event for shortUrlId={}: {}", shortUrlId, ex.getMessage());
        }
    }

    @Override
    @Transactional(readOnly = true)
    public AnalyticsResponse getAnalytics(String shortCode, Long requesterUserId, int days) {
        ShortUrl shortUrl = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found: " + shortCode));

        if (shortUrl.getUser() != null && !shortUrl.getUser().getId().equals(requesterUserId)) {
            throw new ForbiddenException("You do not have permission to view analytics for this link");
        }

        int boundedDays = Math.max(1, Math.min(days, 90));
        LocalDate end = LocalDate.now(ZoneOffset.UTC);
        LocalDate start = end.minusDays(boundedDays - 1L);

        Map<LocalDate, Long> dailyMap = new LinkedHashMap<>();
        for (LocalDate d = start; !d.isAfter(end); d = d.plusDays(1)) {
            dailyMap.put(d, 0L);
        }
        for (Object[] row : clickEventRepository.countDailyClicks(shortUrl.getId(), start)) {
            LocalDate date = (LocalDate) row[0];
            long count = ((Number) row[1]).longValue();
            dailyMap.put(date, count);
        }

        List<DailyClickStat> dailyClicks = new ArrayList<>();
        dailyMap.forEach((date, count) -> dailyClicks.add(new DailyClickStat(date.toString(), count)));

        List<BreakdownStat> browsers = toBreakdown(clickEventRepository.countByBrowser(shortUrl.getId()));
        List<BreakdownStat> operatingSystems = toBreakdown(clickEventRepository.countByOs(shortUrl.getId()));
        List<BreakdownStat> devices = toBreakdown(clickEventRepository.countByDeviceType(shortUrl.getId()));
        List<BreakdownStat> referrers = toBreakdown(clickEventRepository.countByReferer(shortUrl.getId()));

        List<RecentClickStat> recentClicks = clickEventRepository
                .findTop10ByShortUrlIdOrderByClickedAtDesc(shortUrl.getId())
                .stream()
                .map(c -> new RecentClickStat(c.getBrowser(), c.getOs(), c.getDeviceType(), c.getReferer(), c.getClickedAt()))
                .toList();

        long eventCount = clickEventRepository.countByShortUrlId(shortUrl.getId());
        long totalClicks = Math.max(shortUrl.getClickCount(), eventCount);

        String cleanBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;

        return new AnalyticsResponse(
                shortUrl.getShortCode(),
                cleanBase + "/" + shortUrl.getShortCode(),
                shortUrl.getOriginalUrl(),
                shortUrl.getTitle(),
                totalClicks,
                shortUrl.isActive(),
                shortUrl.isExpired(),
                shortUrl.getCreatedAt(),
                shortUrl.getExpiresAt(),
                dailyClicks,
                browsers,
                operatingSystems,
                devices,
                referrers,
                recentClicks
        );
    }

    private List<BreakdownStat> toBreakdown(List<Object[]> rows) {
        return rows.stream()
                .map(r -> new BreakdownStat((String) r[0], ((Number) r[1]).longValue()))
                .toList();
    }
}
