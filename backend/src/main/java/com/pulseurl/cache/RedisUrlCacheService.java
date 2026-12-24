package com.pulseurl.cache;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Optional;

@Slf4j
@Service
@RequiredArgsConstructor
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "true")
public class RedisUrlCacheService implements UrlCacheService {

    private static final String KEY_PREFIX = "pulseurl:url:";

    private final StringRedisTemplate redisTemplate;
    private final ObjectMapper objectMapper;

    @Override
    public Optional<CachedUrlEntry> get(String shortCode) {
        try {
            String raw = redisTemplate.opsForValue().get(KEY_PREFIX + shortCode);
            if (raw == null) {
                return Optional.empty();
            }
            return Optional.of(objectMapper.readValue(raw, CachedUrlEntry.class));
        } catch (Exception ex) {
            log.warn("Redis cache read failed for {}: {}", shortCode, ex.getMessage());
            return Optional.empty();
        }
    }

    @Override
    public void put(String shortCode, CachedUrlEntry entry, Duration ttl) {
        if (ttl == null || ttl.isZero() || ttl.isNegative()) {
            return;
        }
        try {
            String json = objectMapper.writeValueAsString(entry);
            redisTemplate.opsForValue().set(KEY_PREFIX + shortCode, json, ttl);
        } catch (JsonProcessingException | RuntimeException ex) {
            log.warn("Redis cache write failed for {}: {}", shortCode, ex.getMessage());
        }
    }

    @Override
    public void evict(String shortCode) {
        try {
            redisTemplate.delete(KEY_PREFIX + shortCode);
        } catch (RuntimeException ex) {
            log.warn("Redis cache eviction failed for {}: {}", shortCode, ex.getMessage());
        }
    }
}
