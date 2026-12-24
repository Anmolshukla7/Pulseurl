package com.pulseurl.ratelimit;

import io.github.bucket4j.ConsumptionProbe;

public interface RateLimitService {
    ConsumptionProbe tryConsume(String key, int capacityPerMinute);
}
