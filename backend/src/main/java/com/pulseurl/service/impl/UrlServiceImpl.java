package com.pulseurl.service.impl;

import com.pulseurl.cache.CachedUrlEntry;
import com.pulseurl.cache.UrlCacheService;
import com.pulseurl.dto.request.CreateShortUrlRequest;
import com.pulseurl.dto.response.PageResponse;
import com.pulseurl.dto.response.ShortUrlResponse;
import com.pulseurl.entity.ShortUrl;
import com.pulseurl.entity.User;
import com.pulseurl.exception.BadRequestException;
import com.pulseurl.exception.ConflictException;
import com.pulseurl.exception.ForbiddenException;
import com.pulseurl.exception.ResourceNotFoundException;
import com.pulseurl.exception.UrlExpiredException;
import com.pulseurl.repository.ClickEventRepository;
import com.pulseurl.repository.ShortUrlRepository;
import com.pulseurl.repository.UserRepository;
import com.pulseurl.service.AnalyticsService;
import com.pulseurl.service.UrlService;
import com.pulseurl.util.Base62Encoder;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.Duration;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Slf4j
@Service
@RequiredArgsConstructor
public class UrlServiceImpl implements UrlService {

    private static final Set<String> RESERVED_ALIASES = Set.of(
            "api", "swagger-ui", "v3", "actuator", "h2-console", "login", "register", "dashboard", "analytics", "health"
    );

    private final ShortUrlRepository shortUrlRepository;
    private final ClickEventRepository clickEventRepository;
    private final UserRepository userRepository;
    private final UrlCacheService urlCacheService;
    private final AnalyticsService analyticsService;

    @Value("${app.base-url:http://localhost:8080}")
    private String baseUrl;

    @Value("${app.cache.ttl-hours:24}")
    private long cacheTtlHours;

    @Override
    @Transactional
    public ShortUrlResponse createShortUrl(CreateShortUrlRequest request, Long userId) {
        User owner = (userId != null)
                ? userRepository.findById(userId).orElseThrow(() -> new ResourceNotFoundException("User not found"))
                : null;

        Instant expiresAt = (request.ttlHours() != null)
                ? Instant.now().plus(request.ttlHours(), ChronoUnit.HOURS)
                : null;

        String title = StringUtils.hasText(request.title()) ? request.title().trim() : null;
        boolean hasCustomAlias = StringUtils.hasText(request.customAlias());

        ShortUrl entity;
        if (hasCustomAlias) {
            String alias = request.customAlias().trim();
            if (RESERVED_ALIASES.contains(alias.toLowerCase())) {
                throw new BadRequestException("Custom alias '" + alias + "' is reserved");
            }
            if (shortUrlRepository.existsByShortCode(alias)) {
                throw new ConflictException("Custom alias '" + alias + "' is already in use");
            }
            entity = ShortUrl.builder()
                    .shortCode(alias)
                    .originalUrl(request.originalUrl().trim())
                    .title(title)
                    .customAlias(true)
                    .expiresAt(expiresAt)
                    .user(owner)
                    .build();
            entity = shortUrlRepository.save(entity);
        } else {
            String tempCode = "_tmp_" + UUID.randomUUID().toString().substring(0, 12);
            entity = ShortUrl.builder()
                    .shortCode(tempCode)
                    .originalUrl(request.originalUrl().trim())
                    .title(title)
                    .customAlias(false)
                    .expiresAt(expiresAt)
                    .user(owner)
                    .build();
            entity = shortUrlRepository.saveAndFlush(entity);
            entity.setShortCode(Base62Encoder.encode(entity.getId()));
            entity = shortUrlRepository.save(entity);
        }

        cacheShortUrl(entity);
        return toResponse(entity);
    }

    @Override
    @Transactional(readOnly = true)
    public String resolveOriginalUrl(String shortCode, String userAgent, String referer, String ipAddress) {
        Optional<CachedUrlEntry> cached = urlCacheService.get(shortCode);
        if (cached.isPresent()) {
            CachedUrlEntry entry = cached.get();
            if (!entry.active()) {
                urlCacheService.evict(shortCode);
                throw new ResourceNotFoundException("Short URL is disabled");
            }
            if (entry.isExpired()) {
                urlCacheService.evict(shortCode);
                throw new UrlExpiredException("Short URL has expired");
            }
            analyticsService.recordClick(entry.id(), userAgent, referer, ipAddress);
            return entry.originalUrl();
        }

        ShortUrl entity = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found: " + shortCode));

        if (!entity.isActive()) {
            throw new ResourceNotFoundException("Short URL is disabled");
        }
        if (entity.isExpired()) {
            throw new UrlExpiredException("Short URL has expired");
        }

        cacheShortUrl(entity);
        analyticsService.recordClick(entity.getId(), userAgent, referer, ipAddress);
        return entity.getOriginalUrl();
    }

    @Override
    @Transactional(readOnly = true)
    public PageResponse<ShortUrlResponse> getUserUrls(Long userId, String query, int page, int size) {
        PageRequest pageable = PageRequest.of(Math.max(0, page), Math.min(50, Math.max(1, size)));
        Page<ShortUrl> result = StringUtils.hasText(query)
                ? shortUrlRepository.searchByUser(userId, query.trim(), pageable)
                : shortUrlRepository.findByUserIdOrderByCreatedAtDesc(userId, pageable);

        return new PageResponse<>(
                result.getContent().stream().map(this::toResponse).toList(),
                result.getNumber(),
                result.getSize(),
                result.getTotalElements(),
                result.getTotalPages(),
                result.isLast()
        );
    }

    @Override
    @Transactional
    public ShortUrlResponse toggleActive(String shortCode, Long userId) {
        ShortUrl entity = findOwnedUrl(shortCode, userId);
        entity.setActive(!entity.isActive());
        ShortUrl saved = shortUrlRepository.save(entity);
        if (saved.isActive() && !saved.isExpired()) {
            cacheShortUrl(saved);
        } else {
            urlCacheService.evict(shortCode);
        }
        return toResponse(saved);
    }

    @Override
    @Transactional
    public void deleteUrl(String shortCode, Long userId) {
        ShortUrl entity = findOwnedUrl(shortCode, userId);
        urlCacheService.evict(shortCode);
        clickEventRepository.deleteByShortUrlId(entity.getId());
        shortUrlRepository.delete(entity);
    }

    private ShortUrl findOwnedUrl(String shortCode, Long userId) {
        ShortUrl entity = shortUrlRepository.findByShortCode(shortCode)
                .orElseThrow(() -> new ResourceNotFoundException("Short URL not found: " + shortCode));
        if (entity.getUser() == null || !entity.getUser().getId().equals(userId)) {
            throw new ForbiddenException("You do not have permission to modify this short URL");
        }
        return entity;
    }

    private void cacheShortUrl(ShortUrl entity) {
        Duration defaultTtl = Duration.ofHours(cacheTtlHours);
        Duration effectiveTtl = defaultTtl;
        if (entity.getExpiresAt() != null) {
            Duration remaining = Duration.between(Instant.now(), entity.getExpiresAt());
            if (remaining.isZero() || remaining.isNegative()) {
                return;
            }
            effectiveTtl = remaining.compareTo(defaultTtl) < 0 ? remaining : defaultTtl;
        }
        urlCacheService.put(
                entity.getShortCode(),
                new CachedUrlEntry(entity.getId(), entity.getOriginalUrl(), entity.getExpiresAt(), entity.isActive()),
                effectiveTtl
        );
    }

    private ShortUrlResponse toResponse(ShortUrl entity) {
        String cleanBase = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        return new ShortUrlResponse(
                entity.getId(),
                entity.getShortCode(),
                cleanBase + "/" + entity.getShortCode(),
                entity.getOriginalUrl(),
                entity.getTitle(),
                entity.isCustomAlias(),
                entity.isActive(),
                entity.isExpired(),
                entity.getExpiresAt(),
                entity.getClickCount(),
                entity.getCreatedAt()
        );
    }
}
