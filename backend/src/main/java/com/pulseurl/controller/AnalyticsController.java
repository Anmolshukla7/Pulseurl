package com.pulseurl.controller;

import com.pulseurl.dto.response.AnalyticsResponse;
import com.pulseurl.security.CustomUserDetails;
import com.pulseurl.service.AnalyticsService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/urls")
@RequiredArgsConstructor
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    @GetMapping("/{shortCode}/analytics")
    public ResponseEntity<AnalyticsResponse> getAnalytics(
            @PathVariable String shortCode,
            @RequestParam(defaultValue = "7") int days,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        return ResponseEntity.ok(analyticsService.getAnalytics(shortCode, userId, days));
    }
}
