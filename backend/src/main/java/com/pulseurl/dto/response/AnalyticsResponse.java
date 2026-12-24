package com.pulseurl.dto.response;

import java.time.Instant;
import java.util.List;

public record AnalyticsResponse(
        String shortCode,
        String shortUrl,
        String originalUrl,
        String title,
        long totalClicks,
        boolean active,
        boolean expired,
        Instant createdAt,
        Instant expiresAt,
        List<DailyClickStat> dailyClicks,
        List<BreakdownStat> browsers,
        List<BreakdownStat> operatingSystems,
        List<BreakdownStat> devices,
        List<BreakdownStat> referrers,
        List<RecentClickStat> recentClicks
) {
    public record DailyClickStat(String date, long clicks) {}

    public record BreakdownStat(String name, long count) {}

    public record RecentClickStat(
            String browser,
            String os,
            String deviceType,
            String referer,
            Instant clickedAt
    ) {}
}
