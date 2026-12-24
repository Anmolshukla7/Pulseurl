package com.pulseurl.service;

import com.pulseurl.dto.request.CreateShortUrlRequest;
import com.pulseurl.dto.response.PageResponse;
import com.pulseurl.dto.response.ShortUrlResponse;

public interface UrlService {
    ShortUrlResponse createShortUrl(CreateShortUrlRequest request, Long userId);
    String resolveOriginalUrl(String shortCode, String userAgent, String referer, String ipAddress);
    PageResponse<ShortUrlResponse> getUserUrls(Long userId, String query, int page, int size);
    ShortUrlResponse toggleActive(String shortCode, Long userId);
    void deleteUrl(String shortCode, Long userId);
}
