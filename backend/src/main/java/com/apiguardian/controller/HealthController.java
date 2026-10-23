package com.apiguardian.controller;

import com.apiguardian.dto.ApiResponse;
import com.apiguardian.dto.HealthCheckDto;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.sql.DataSource;
import java.sql.Connection;

@RestController
@RequestMapping("/api/v1")
public class HealthController {

    private final DataSource dataSource;

    @Value("${app.ai.provider:FALLBACK_RULE_BASED}")
    private String aiProvider;

    @Value("${app.security.ssrf.allow-loopback:false}")
    private boolean loopbackAllowed;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @GetMapping("/health")
    public ResponseEntity<ApiResponse<HealthCheckDto>> getHealth() {
        String dbStatus = "UP";
        try (Connection conn = dataSource.getConnection()) {
            if (!conn.isValid(2)) {
                dbStatus = "DEGRADED";
            }
        } catch (Exception e) {
            dbStatus = "DOWN: " + e.getMessage();
        }

        boolean isAiFallback = "FALLBACK_RULE_BASED".equalsIgnoreCase(aiProvider);
        HealthCheckDto health = new HealthCheckDto(
                "UP",
                dbStatus,
                aiProvider,
                isAiFallback,
                loopbackAllowed,
                "1.0.0"
        );

        return ResponseEntity.ok(ApiResponse.success(health));
    }
}
