package com.pulseurl.ratelimit;

import io.github.bucket4j.Bandwidth;
import io.github.bucket4j.Bucket;
import io.github.bucket4j.ConsumptionProbe;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

@Service
@ConditionalOnProperty(name = "app.redis.enabled", havingValue = "false", matchIfMissing = true)
public class InMemoryBucket4jRateLimitService implements RateLimitService {

    private final Map<String, Bucket> buckets = new ConcurrentHashMap<>();

    @Override
    public ConsumptionProbe tryConsume(String key, int capacityPerMinute) {
        Bucket bucket = buckets.computeIfAbsent(key + ":" + capacityPerMinute, k ->
                Bucket.builder()
                        .addLimit(Bandwidth.builder()
                                .capacity(capacityPerMinute)
                                .refillGreedy(capacityPerMinute, Duration.ofMinutes(1))
                                .build())
                        .build()
        );
        return bucket.tryConsumeAndReturnRemaining(1);
    }
}
