package com.pulseurl.cache;

import java.time.Instant;

public record CachedUrlEntry(
        Long id,
        String originalUrl,
        Instant expiresAt,
        boolean active
) {
    public boolean isExpired() {
        return expiresAt != null && Instant.now().isAfter(expiresAt);
    }
}
