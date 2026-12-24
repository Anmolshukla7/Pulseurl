package com.pulseurl.service;

import com.pulseurl.repository.ShortUrlRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;

@Slf4j
@Component
@RequiredArgsConstructor
public class ExpiredUrlCleanupJob {

    private final ShortUrlRepository shortUrlRepository;

    @Scheduled(fixedDelayString = "PT15M")
    @Transactional
    public void deactivateExpiredLinks() {
        int updated = shortUrlRepository.deactivateExpiredUrls(Instant.now());
        if (updated > 0) {
            log.info("Deactivated {} expired short URL(s)", updated);
        }
    }
}
