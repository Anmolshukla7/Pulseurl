package com.pulseurl.ratelimit;

import io.github.bucket4j.ConsumptionProbe;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.concurrent.TimeUnit;

@Slf4j
@Component
@RequiredArgsConstructor
public class RateLimitFilter extends OncePerRequestFilter {

    private final RateLimitService rateLimitService;

    @Value("${app.rate-limit.enabled:true}")
    private boolean rateLimitEnabled;

    @Value("${app.rate-limit.create-per-min:15}")
    private int createPerMinute;

    @Value("${app.rate-limit.redirect-per-min:120}")
    private int redirectPerMinute;

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!rateLimitEnabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        String method = request.getMethod();

        int limit = 0;
        String bucketScope = null;

        if ("POST".equalsIgnoreCase(method) && "/api/urls".equals(path)) {
            limit = createPerMinute;
            bucketScope = "create";
        } else if ("GET".equalsIgnoreCase(method) && isRedirectPath(path)) {
            limit = redirectPerMinute;
            bucketScope = "redirect";
        }

        if (bucketScope == null) {
            filterChain.doFilter(request, response);
            return;
        }

        String clientKey = bucketScope + ":" + resolveSubject(request);
        try {
            ConsumptionProbe probe = rateLimitService.tryConsume(clientKey, limit);
            if (probe.isConsumed()) {
                response.setHeader("X-Rate-Limit-Remaining", String.valueOf(probe.getRemainingTokens()));
                filterChain.doFilter(request, response);
            } else {
                long retryAfterSeconds = Math.max(1L, TimeUnit.NANOSECONDS.toSeconds(probe.getNanosToWaitForRefill()));
                response.setStatus(429);
                response.setHeader("Retry-After", String.valueOf(retryAfterSeconds));
                response.setContentType("application/json");
                response.getWriter().write(
                        "{\"status\":429,\"error\":\"Too Many Requests\",\"message\":\"Rate limit exceeded. Try again in "
                                + retryAfterSeconds + " seconds.\"}"
                );
            }
        } catch (RuntimeException ex) {
            log.warn("Rate limiter error (failing open): {}", ex.getMessage());
            filterChain.doFilter(request, response);
        }
    }

    private boolean isRedirectPath(String path) {
        if (!StringUtils.hasText(path) || "/".equals(path)) {
            return false;
        }
        return !path.startsWith("/api/")
                && !path.startsWith("/swagger-ui")
                && !path.startsWith("/v3/api-docs")
                && !path.startsWith("/actuator")
                && !path.startsWith("/h2-console")
                && !path.contains(".");
    }

    private String resolveSubject(HttpServletRequest request) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth != null && auth.isAuthenticated() && !"anonymousUser".equals(auth.getPrincipal())) {
            return "user:" + auth.getName();
        }
        String forwarded = request.getHeader("X-Forwarded-For");
        if (StringUtils.hasText(forwarded)) {
            return "ip:" + forwarded.split(",")[0].trim();
        }
        return "ip:" + request.getRemoteAddr();
    }
}
