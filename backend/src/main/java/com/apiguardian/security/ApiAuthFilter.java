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
import java.security.MessageDigest;
import java.util.Locale;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 10)
public class ApiAuthFilter extends OncePerRequestFilter {

    private final ObjectMapper objectMapper;

    @Value("${app.security.auth.api-token:}")
    private String apiToken;

    @Value("${app.security.auth.admin-token:}")
    private String adminToken;

    public ApiAuthFilter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public boolean isApiAuthRequired() {
        return apiToken != null && !apiToken.isBlank();
    }

    public boolean isAdminAuthRequired() {
        return adminToken != null && !adminToken.isBlank();
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request,
                                    HttpServletResponse response,
                                    FilterChain filterChain) throws ServletException, IOException {
        String method = request.getMethod().toUpperCase(Locale.ROOT);
        if ("OPTIONS".equals(method)) {
            filterChain.doFilter(request, response);
            return;
        }

        String path = request.getRequestURI();
        if (isPublicEndpoint(path)) {
            filterChain.doFilter(request, response);
            return;
        }

        boolean protectedPath = path.startsWith("/api/v1/");
        if (!protectedPath) {
            filterChain.doFilter(request, response);
            return;
        }

        // Check destructive admin token if configured
        if (isAdminAuthRequired() && isDestructiveEndpoint(method, path)) {
            String suppliedAdmin = extractToken(request, "X-Admin-Token");
            if (!constantTimeEquals(adminToken.trim(), suppliedAdmin)
                    && !(isApiAuthRequired() && constantTimeEquals(adminToken.trim(), extractToken(request, "X-API-Guardian-Token")))) {
                writeUnauthorized(response, HttpStatus.FORBIDDEN, "ADMIN_AUTH_REQUIRED",
                        "Valid admin token is required for destructive operations.");
                return;
            }
        }

        // Check general API token if configured
        if (isApiAuthRequired()) {
            String supplied = extractToken(request, "X-API-Guardian-Token");
            boolean matchesApi = constantTimeEquals(apiToken.trim(), supplied);
            boolean matchesAdmin = isAdminAuthRequired() && constantTimeEquals(adminToken.trim(), supplied);
            if (!matchesApi && !matchesAdmin) {
                writeUnauthorized(response, HttpStatus.UNAUTHORIZED, "UNAUTHORIZED",
                        "Valid API access token is required. Configure token in Settings or send Authorization: Bearer <token>.");
                return;
            }
        }

        filterChain.doFilter(request, response);
    }

    private boolean isPublicEndpoint(String path) {
        return "/api/v1/health".equals(path)
                || path.startsWith("/api/v1/mock/")
                || "/api/v1/mock".equals(path)
                || path.startsWith("/actuator/health");
    }

    private boolean isDestructiveEndpoint(String method, String path) {
        if (!"DELETE".equals(method)) {
            return false;
        }
        return path.equals("/api/v1/history")
                || path.startsWith("/api/v1/history/")
                || path.startsWith("/api/v1/collections/")
                || path.startsWith("/api/v1/tests/");
    }

    private String extractToken(HttpServletRequest request, String customHeader) {
        String custom = request.getHeader(customHeader);
        if (custom != null && !custom.isBlank()) {
            return custom.trim();
        }
        String auth = request.getHeader("Authorization");
        if (auth != null && auth.regionMatches(true, 0, "Bearer ", 0, 7)) {
            return auth.substring(7).trim();
        }
        return null;
    }

    private boolean constantTimeEquals(String expected, String actual) {
        if (expected == null || actual == null) return false;
        return MessageDigest.isEqual(
                expected.getBytes(StandardCharsets.UTF_8),
                actual.getBytes(StandardCharsets.UTF_8)
        );
    }

    private void writeUnauthorized(HttpServletResponse response, HttpStatus status, String code, String message) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        response.getWriter().write(objectMapper.writeValueAsString(ApiResponse.error(code, message, null)));
    }
}
