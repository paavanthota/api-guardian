package com.apiguardian.security;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@TestPropertySource(properties = {
        "app.security.auth.api-token=test-api-token-123",
        "app.security.auth.admin-token=test-admin-token-456",
        "app.security.rate-limit.enabled=true",
        "app.security.rate-limit.ai-per-minute=2"
})
class SecurityFiltersTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void publicHealthRemainsAccessibleAndReportsAuthFlags() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.authRequired").value(true))
                .andExpect(jsonPath("$.data.adminAuthRequired").value(true))
                .andExpect(jsonPath("$.data.rateLimitEnabled").value(true));
    }

    @Test
    void protectedEndpointsRequireValidTokenAndDestructiveRequiresAdminToken() throws Exception {
        mockMvc.perform(get("/api/v1/collections"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"));

        mockMvc.perform(get("/api/v1/collections")
                        .header("Authorization", "Bearer test-api-token-123"))
                .andExpect(status().isOk());

        // API token cannot execute destructive DELETE when admin token is configured
        mockMvc.perform(delete("/api/v1/history?confirm=true")
                        .header("Authorization", "Bearer test-api-token-123"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("ADMIN_AUTH_REQUIRED"));

        // Admin token succeeds
        mockMvc.perform(delete("/api/v1/history?confirm=true")
                        .header("X-API-Guardian-Token", "test-api-token-123")
                        .header("X-Admin-Token", "test-admin-token-456"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.cleared").value(true));
    }

    @Test
    void rateLimiterBlocksExcessiveAiRequestsWith429() throws Exception {
        String body = "{\"statusCode\":400,\"method\":\"GET\",\"url\":\"https://api.example.com/test\"}";

        mockMvc.perform(post("/api/v1/ai/analyze")
                        .header("Authorization", "Bearer test-api-token-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/analyze")
                        .header("Authorization", "Bearer test-api-token-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isOk());

        mockMvc.perform(post("/api/v1/ai/analyze")
                        .header("Authorization", "Bearer test-api-token-123")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isTooManyRequests())
                .andExpect(header().exists("Retry-After"))
                .andExpect(jsonPath("$.error.code").value("RATE_LIMIT_EXCEEDED"));
    }
}
