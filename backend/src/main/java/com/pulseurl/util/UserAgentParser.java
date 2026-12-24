package com.pulseurl.util;

import java.net.URI;

public final class UserAgentParser {

    public record ParsedAgent(String browser, String os, String deviceType) {}

    private UserAgentParser() {}

    public static ParsedAgent parse(String userAgent) {
        if (userAgent == null || userAgent.isBlank()) {
            return new ParsedAgent("Unknown", "Unknown", "Unknown");
        }
        String ua = userAgent.toLowerCase();

        String browser;
        if (ua.contains("edg/") || ua.contains("edge/")) {
            browser = "Edge";
        } else if (ua.contains("opr/") || ua.contains("opera")) {
            browser = "Opera";
        } else if (ua.contains("chrome/") && !ua.contains("chromium")) {
            browser = "Chrome";
        } else if (ua.contains("firefox/")) {
            browser = "Firefox";
        } else if (ua.contains("safari/") && !ua.contains("chrome/")) {
            browser = "Safari";
        } else if (ua.contains("curl") || ua.contains("postman") || ua.contains("http") || ua.contains("bot")) {
            browser = "API / Bot";
        } else {
            browser = "Other";
        }

        String os;
        if (ua.contains("android")) {
            os = "Android";
        } else if (ua.contains("iphone") || ua.contains("ipad") || ua.contains("ios")) {
            os = "iOS";
        } else if (ua.contains("windows")) {
            os = "Windows";
        } else if (ua.contains("mac os") || ua.contains("macintosh")) {
            os = "macOS";
        } else if (ua.contains("linux")) {
            os = "Linux";
        } else {
            os = "Other";
        }

        String deviceType;
        if (ua.contains("ipad") || ua.contains("tablet")) {
            deviceType = "Tablet";
        } else if (ua.contains("mobi") || ua.contains("android") || ua.contains("iphone")) {
            deviceType = "Mobile";
        } else if ("API / Bot".equals(browser)) {
            deviceType = "API / Bot";
        } else {
            deviceType = "Desktop";
        }

        return new ParsedAgent(browser, os, deviceType);
    }

    public static String normalizeReferer(String referer) {
        if (referer == null || referer.isBlank()) {
            return "Direct";
        }
        try {
            URI uri = URI.create(referer.trim());
            String host = uri.getHost();
            return (host != null && !host.isBlank()) ? host.replaceFirst("^www\\.", "") : "Direct";
        } catch (IllegalArgumentException ex) {
            return "Direct";
        }
    }
}
