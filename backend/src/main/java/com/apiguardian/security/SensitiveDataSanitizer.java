package com.apiguardian.security;

import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@Component
public class SensitiveDataSanitizer {

    private static final Set<String> SENSITIVE_HEADER_KEYS = Set.of(
            "authorization",
            "proxy-authorization",
            "cookie",
            "set-cookie",
            "x-api-key",
            "api-key",
            "apikey",
            "token",
            "x-auth-token",
            "secret",
            "x-access-token"
    );

    private static final Pattern SENSITIVE_JSON_PATTERN = Pattern.compile(
            "(?i)(\"(?:password|token|secret|apiKey|api_key|accessToken|access_token|refreshToken|refresh_token|client_secret|auth)\"\\s*:\\s*\")([^\"]+)(\")"
    );

    private static final Pattern SENSITIVE_QUERY_PATTERN = Pattern.compile(
            "(?i)([?&](?:api_key|apikey|token|access_token|refresh_token|secret|password|auth|key)=)([^&#]+)"
    );

    public Map<String, String> sanitizeHeaders(Map<String, String> headers) {
        if (headers == null) return null;
        Map<String, String> sanitized = new HashMap<>();
        for (Map.Entry<String, String> entry : headers.entrySet()) {
            if (entry.getKey() != null) {
                String lowerKey = entry.getKey().toLowerCase(Locale.ROOT);
                if (SENSITIVE_HEADER_KEYS.contains(lowerKey)) {
                    sanitized.put(entry.getKey(), "****** [REDACTED]");
                } else {
                    sanitized.put(entry.getKey(), entry.getValue());
                }
            }
        }
        return sanitized;
    }

    public String sanitizeBody(String body) {
        if (body == null || body.trim().isEmpty()) {
            return body;
        }
        return SENSITIVE_JSON_PATTERN.matcher(body).replaceAll("$1[REDACTED]$3");
    }

    public String sanitizeUrl(String url) {
        if (url == null || url.trim().isEmpty()) {
            return url;
        }
        return SENSITIVE_QUERY_PATTERN.matcher(url).replaceAll("$1[REDACTED]");
    }
}
