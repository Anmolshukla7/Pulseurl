package com.pulseurl.dto.request;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record CreateShortUrlRequest(
        @NotBlank(message = "Original URL is required")
        @Size(max = 2048, message = "URL cannot exceed 2048 characters")
        @Pattern(regexp = "^https?://.+", message = "URL must start with http:// or https://")
        String originalUrl,

        @Size(max = 120, message = "Title cannot exceed 120 characters")
        String title,

        @Pattern(regexp = "^$|^[a-zA-Z0-9_-]{3,32}$", message = "Custom alias must be 3-32 alphanumeric characters, '-' or '_'")
        String customAlias,

        @Min(value = 1, message = "TTL must be at least 1 hour")
        @Max(value = 8760, message = "TTL cannot exceed 8760 hours (1 year)")
        Integer ttlHours
) {}
