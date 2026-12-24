package com.pulseurl.dto.response;

import java.time.Instant;

public record ShortUrlResponse(
        Long id,
        String shortCode,
        String shortUrl,
        String originalUrl,
        String title,
        boolean customAlias,
        boolean active,
        boolean expired,
        Instant expiresAt,
        long clickCount,
        Instant createdAt
) {}
