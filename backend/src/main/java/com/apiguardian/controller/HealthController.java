package com.apiguardian.controller;

import com.apiguardian.ai.AiDebuggingService;
import com.apiguardian.dto.ApiResponse;
import com.apiguardian.dto.HealthCheckDto;
import com.apiguardian.security.ApiAuthFilter;
import com.apiguardian.security.ApiRateLimitFilter;
import com.apiguardian.security.SsrfValidator;
import jakarta.servlet.http.HttpServletRequest;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.MigrationInfo;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.DatabaseMetaData;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private static final Logger log = LoggerFactory.getLogger(HealthController.class);

    private final DataSource dataSource;
    private final AiDebuggingService aiDebuggingService;
    private final SsrfValidator ssrfValidator;
    private final ApiAuthFilter apiAuthFilter;
    private final ApiRateLimitFilter apiRateLimitFilter;
    private final Flyway flyway;
    private volatile String cachedFlywayVersion;

    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    public HealthController(DataSource dataSource,
                            AiDebuggingService aiDebuggingService,
                            SsrfValidator ssrfValidator,
                            ApiAuthFilter apiAuthFilter,
                            ApiRateLimitFilter apiRateLimitFilter,
                            @Autowired(required = false) Flyway flyway) {
        this.dataSource = dataSource;
        this.aiDebuggingService = aiDebuggingService;
        this.ssrfValidator = ssrfValidator;
        this.apiAuthFilter = apiAuthFilter;
        this.apiRateLimitFilter = apiRateLimitFilter;
        this.flyway = flyway;
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<HealthCheckDto>> getHealth(HttpServletRequest request) {
        String dbStatus = "UP";
        String dbProduct = "Unavailable";
        try (Connection conn = dataSource.getConnection()) {
            if (!conn.isValid(2)) {
                dbStatus = "DEGRADED";
            } else {
                DatabaseMetaData meta = conn.getMetaData();
                if (meta != null) {
                    dbProduct = meta.getDatabaseProductName() + " " + meta.getDatabaseProductVersion();
                } else {
                    dbProduct = "SQL Database";
                }
            }
        } catch (Exception e) {
            log.warn("Database health check failed: {}", e.getMessage());
            dbStatus = "DOWN";
        }

        String appStatus = "UP".equals(dbStatus) ? "UP" : "DEGRADED";
        boolean isAiFallback = aiDebuggingService.isFallbackActive();

        HealthCheckDto health = new HealthCheckDto(
                appStatus,
                dbStatus,
                aiDebuggingService.getProviderName(),
                isAiFallback,
                ssrfValidator.isAllowLoopback(),
                "1.0.0"
        );
        health.setBackend("UP");
        health.setDatabaseProduct(dbProduct);
        health.setAiConfigured(!isAiFallback);
        health.setAiStatus(isAiFallback ? "FALLBACK_RULE_BASED" : "LIVE_LLM");
        health.setAuthRequired(apiAuthFilter.isApiAuthRequired());
        health.setAdminAuthRequired(apiAuthFilter.isAdminAuthRequired());
        health.setRateLimitEnabled(apiRateLimitFilter.isEnabled());
        health.setFlywayVersion(resolveFlywayVersion(dbStatus));
        health.setAllowedPorts(ssrfValidator.getAllowedPortsList().stream().sorted().toList());
        health.setMockBaseUrl(resolveMockBaseUrl(request));

        return ResponseEntity.ok(ApiResponse.success(health));
    }

    private String resolveFlywayVersion(String dbStatus) {
        if (!"UP".equals(dbStatus)) {
            return "Unavailable";
        }
        if (flyway == null) {
            return "Disabled";
        }
        if (cachedFlywayVersion != null) {
            return cachedFlywayVersion;
        }
        try {
            MigrationInfo current = flyway.info().current();
            if (current != null && current.getVersion() != null) {
                cachedFlywayVersion = "V" + current.getVersion().getVersion() + " (" + current.getState().getDisplayName() + ")";
                return cachedFlywayVersion;
            }
            return "No Migrations";
        } catch (Exception e) {
            log.warn("Failed to inspect Flyway status: {}", e.getMessage());
            return "Unknown";
        }
    }

    private String resolveMockBaseUrl(HttpServletRequest request) {
        if (publicBaseUrl != null && !publicBaseUrl.trim().isEmpty()) {
            return publicBaseUrl.trim().replaceAll("/+$", "") + "/api/v1/mock";
        }
        try {
            String base = ServletUriComponentsBuilder.fromRequestUri(request)
                    .replacePath(null)
                    .replaceQuery(null)
                    .build()
                    .toUriString();
            return base + "/api/v1/mock";
        } catch (Exception e) {
            return "/api/v1/mock";
        }
    }
}
