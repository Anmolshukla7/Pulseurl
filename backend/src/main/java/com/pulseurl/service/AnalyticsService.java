package com.pulseurl.service;

import com.pulseurl.dto.response.AnalyticsResponse;

public interface AnalyticsService {
    void recordClick(Long shortUrlId, String userAgent, String referer, String ipAddress);
    AnalyticsResponse getAnalytics(String shortCode, Long requesterUserId, int days);
}
