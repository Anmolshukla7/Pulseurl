package com.pulseurl.cache;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;

@Service
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryUrlCacheService implements UrlCacheService {

    private record CacheRecord(CachedUrlEntry entry, Instant cacheExpiresAt) {}

    private final Map<String, CacheRecord> store = new ConcurrentHashMap<>();

    @Override
    public Optional<CachedUrlEntry> get(String shortCode) {
        CacheRecord record = store.get(shortCode);
        if (record == null) {
            return Optional.empty();
        }
        if (Instant.now().isAfter(record.cacheExpiresAt())) {
            store.remove(shortCode);
            return Optional.empty();
        }
        return Optional.of(record.entry());
    }

    @Override
    public void put(String shortCode, CachedUrlEntry entry, Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            return;
        }
        store.put(shortCode, new CacheRecord(entry, Instant.now().plus(ttl)));
    }

    @Override
    public void evict(String shortCode) {
        store.remove(shortCode);
    }
}
