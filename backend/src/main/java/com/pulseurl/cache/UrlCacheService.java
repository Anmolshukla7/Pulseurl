package com.pulseurl.cache;

import java.time.Duration;
import java.util.Optional;

public interface UrlCacheService {
    Optional<CachedUrlEntry> get(String shortCode);
    void put(String shortCode, CachedUrlEntry entry, Duration ttl);
    void evict(String shortCode);
}
