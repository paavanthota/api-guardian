package com.apiguardian.security;

import com.apiguardian.dto.ApiResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicLong;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 20)
public class ApiRateLimitFilter extends OncePerRequestFilter {

    private static final long WINDOW_MILLIS = 60_000L;
    private static final int MAX_BUCKET_ENTRIES = 10_000;

    private final ObjectMapper objectMapper;
    private final Map<String, WindowCounter> counters = new ConcurrentHashMap<>();
    private final AtomicLong lastCleanupAt = new AtomicLong(System.currentTimeMillis());

    @Value("${app.security.rate-limit.enabled:true}")
    private boolean enabled;

    @Value("${app.security.rate-limit.execute-per-minute:60}")
    private int executePerMinute;

    @Value("${app.security.rate-limit.ai-per-minute:20}")
    private int aiPerMinute;

    @Value("${app.security.rate-limit.write-per-minute:60}")
    private int writePerMinute;

    public ApiRateLimitFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean isEnabled() {
        return enabled;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        if (!enabled) {
            filterChain.doFilter(request, response);
            return;
        }

        String method = request.getMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        LimitPolicy policy = resolvePolicy(method, path);
        if (policy == null) {
            filterChain.doFilter(request, response);
            return;
        }

        long now = System.currentTimeMillis();
        cleanupStaleEntriesIfNeeded(now);

        String clientIp = request.getRemoteAddr() != null ? request.getRemoteAddr() : "unknown";
        String key = clientIp + "|" + policy.bucket();
        WindowCounter counter = counters.computeIfAbsent(key, k -> new WindowCounter(now));
        RateCheckResult result = counter.incrementAndCheck(now, policy.limit());

        response.setHeader("X-RateLimit-Limit", String.valueOf(policy.limit()));
        response.setHeader("X-RateLimit-Remaining", String.valueOf(Math.max(0, result.remaining())));

        if (!result.allowed()) {
            long retryAfterSec = Math.max(1L, (result.resetAtMillis() - now + 999L) / 1000L);
            response.setHeader("Retry-After", String.valueOf(retryAfterSec));
            response.setStatus(HttpStatus.TOO_MANY_REQUESTS.value());
            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
            response.getWriter().write(objectMapper.writeValueAsString(
                    ApiResponse.error(
                            "RATE_LIMIT_EXCEEDED",
                            "Too many requests for " + policy.bucket() + ". Please wait " + retryAfterSec + "s and retry.",
                            null
                    )
            ));
            return;
        }

        filterChain.doFilter(request, response);
    }

    private LimitPolicy resolvePolicy(String method, String path) {
        if (!path.startsWith("/api/v1/") || "/api/v1/health".equals(path) || path.startsWith("/api/v1/mock")) {
            return null;
        }
        if ("POST".equals(method) && ("/api/v1/requests/execute".equals(path) || path.matches("^/api/v1/tests/suites/\\d+/run$"))) {
            return new LimitPolicy("proxy-execute", Math.max(1, executePerMinute));
        }
        if ("POST".equals(method) && "/api/v1/ai/analyze".equals(path)) {
            return new LimitPolicy("ai-analyze", Math.max(1, aiPerMinute));
        }
        if ("POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method)) {
            return new LimitPolicy("api-write", Math.max(1, writePerMinute));
        }
        return null;
    }

    private void cleanupStaleEntriesIfNeeded(long now) {
        long prev = lastCleanupAt.get();
        if (counters.size() > MAX_BUCKET_ENTRIES || (now - prev > WINDOW_MILLIS * 5 && lastCleanupAt.compareAndSet(prev, now))) {
            counters.entrySet().removeIf(entry -> entry.getValue().isExpired(now));
        }
    }

    private record LimitPolicy(String bucket, int limit) {}

    private record RateCheckResult(boolean allowed, int remaining, long resetAtMillis) {}

    private static final class WindowCounter {
        private long windowStart;
        private int count;

        WindowCounter(long now) {
            this.windowStart = now;
        }

        synchronized RateCheckResult incrementAndCheck(long now, int limit) {
            if (now - windowStart >= WINDOW_MILLIS) {
                windowStart = now;
                count = 0;
            }
            count++;
            boolean allowed = count <= limit;
            int remaining = Math.max(0, limit - count);
            return new RateCheckResult(allowed, remaining, windowStart + WINDOW_MILLIS);
        }

        synchronized boolean isExpired(long now) {
            return now - windowStart >= WINDOW_MILLIS * 2;
        }
    }
}
