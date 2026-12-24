package com.pulseurl.controller;

import com.pulseurl.dto.request.CreateShortUrlRequest;
import com.pulseurl.dto.response.PageResponse;
import com.pulseurl.dto.response.ShortUrlResponse;
import com.pulseurl.security.CustomUserDetails;
import com.pulseurl.service.UrlService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/urls")
@RequiredArgsConstructor
public class UrlController {

    private final UrlService urlService;

    @PostMapping
    public ResponseEntity<ShortUrlResponse> createShortUrl(
            @Valid @RequestBody CreateShortUrlRequest request,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        Long userId = (principal != null) ? principal.getId() : null;
        return ResponseEntity.status(HttpStatus.CREATED).body(urlService.createShortUrl(request, userId));
    }

    @GetMapping
    public ResponseEntity<PageResponse<ShortUrlResponse>> getMyUrls(
            @AuthenticationPrincipal CustomUserDetails principal,
            @RequestParam(required = false) String query,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size
    ) {
        return ResponseEntity.ok(urlService.getUserUrls(principal.getId(), query, page, size));
    }

    @PatchMapping("/{shortCode}/toggle")
    public ResponseEntity<ShortUrlResponse> toggleActive(
            @PathVariable String shortCode,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        return ResponseEntity.ok(urlService.toggleActive(shortCode, principal.getId()));
    }

    @DeleteMapping("/{shortCode}")
    public ResponseEntity<Map<String, String>> deleteUrl(
            @PathVariable String shortCode,
            @AuthenticationPrincipal CustomUserDetails principal
    ) {
        urlService.deleteUrl(shortCode, principal.getId());
        return ResponseEntity.ok(Map.of("message", "Short URL deleted successfully"));
    }
}
