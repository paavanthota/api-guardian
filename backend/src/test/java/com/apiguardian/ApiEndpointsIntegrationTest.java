package com.apiguardian;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiEndpointsIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void healthEndpointReportsConsistentStatusAndAiFallback() throws Exception {
        mockMvc.perform(get("/api/v1/health"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.status").value("UP"))
                .andExpect(jsonPath("$.data.database").value("UP"))
                .andExpect(jsonPath("$.data.aiFallbackActive").value(true))
                .andExpect(jsonPath("$.data.allowedPorts").isArray())
                .andExpect(jsonPath("$.data.mockBaseUrl").isNotEmpty());
    }

    @Test
    void corsAllowsDeployedVercelFrontendOrigin() throws Exception {
        mockMvc.perform(options("/api/v1/health")
                        .header("Origin", "https://api-guardian-tawny.vercel.app")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "https://api-guardian-tawny.vercel.app"));
    }

    @Test
    void collectionsProtectDemoAndRejectDuplicatesAndInvalidIds() throws Exception {
        // Demo collection is seeded as id 1 and cannot be deleted
        mockMvc.perform(get("/api/v1/collections"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data[0].isDemo").value(true));

        mockMvc.perform(delete("/api/v1/collections/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("DEMO_COLLECTION_PROTECTED"));

        // Create collection
        MvcResult createRes = mockMvc.perform(post("/api/v1/collections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Auth Regression\",\"description\":\"Test collection\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("Auth Regression"))
                .andReturn();

        JsonNode createdNode = objectMapper.readTree(createRes.getResponse().getContentAsString());
        long createdId = createdNode.path("data").path("id").asLong();

        // Duplicate name rejected with 409 Conflict
        mockMvc.perform(post("/api/v1/collections")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"auth regression\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.error.code").value("DUPLICATE_COLLECTION"));

        // Nonexistent collection requests return 404
        mockMvc.perform(get("/api/v1/collections/99999/requests"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));

        // Clean up created test collection
        mockMvc.perform(delete("/api/v1/collections/" + createdId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.deleted").value(true));
    }

    @Test
    void malformedJsonAndUnknownLearningTopicReturnCleanJsonErrors() throws Exception {
        mockMvc.perform(post("/api/v1/requests/execute")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{invalid json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("INVALID_JSON_PAYLOAD"));

        mockMvc.perform(get("/api/v1/learning/topics/nonexistent-topic"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.success").value(false))
                .andExpect(jsonPath("$.error.code").value("RESOURCE_NOT_FOUND"));
    }

    @Test
    void testSuitesSupportAddingCasesAndEvaluatingAssertions() throws Exception {
        MvcResult suiteRes = mockMvc.perform(post("/api/v1/tests/suites")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\":\"Suite Integration\",\"description\":\"Verify assertions\"}"))
                .andExpect(status().isOk())
                .andReturn();

        long suiteId = objectMapper.readTree(suiteRes.getResponse().getContentAsString())
                .path("data").path("id").asLong();

        // Add test case to existing suite without creating duplicate suite
        mockMvc.perform(post("/api/v1/tests/suites/" + suiteId + "/cases")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "SSRF blocked case",
                                  "method": "GET",
                                  "url": "http://169.254.169.254/latest/meta-data/",
                                  "assertions": [
                                    {"type": "STATUS_CODE", "targetProperty": "", "operator": "EQUALS", "expectedValue": "200"}
                                  ]
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.name").value("SSRF blocked case"));

        // Verify GET /api/v1/tests/suites and /suites/{id} serialize lazy testCases cleanly (no LazyInitializationException)
        mockMvc.perform(get("/api/v1/tests/suites"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data[0].casesCount").value(1));

        mockMvc.perform(get("/api/v1/tests/suites/" + suiteId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.testCases", hasSize(1)));

        // Running suite with SSRF blocked target records FAILED run instead of rolling back with 500
        mockMvc.perform(post("/api/v1/tests/suites/" + suiteId + "/run"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.status").value("FAILED"))
                .andExpect(jsonPath("$.data.failedTests").value(1));

        // Verify GET /api/v1/tests/runs serializes lazy assertionResults cleanly
        mockMvc.perform(get("/api/v1/tests/runs?page=0&size=10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))))
                .andExpect(jsonPath("$.data.content[0].assertionResults", hasSize(1)));

        // Clean up suite
        mockMvc.perform(delete("/api/v1/tests/suites/" + suiteId))
                .andExpect(status().isOk());
    }

    @Test
    void aiAnalyzeUsesFallbackAndPersistsAndHistoryFiltersWork() throws Exception {
        mockMvc.perform(post("/api/v1/ai/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"statusCode\":401,\"method\":\"GET\",\"url\":\"https://api.example.com/me\",\"beginnerFriendly\":true}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.fallbackActive").value(true))
                .andExpect(jsonPath("$.data.likelyCauses", hasSize(greaterThan(0))));

        mockMvc.perform(get("/api/v1/history?page=0&size=10&method=GET&errorOnly=true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data.content").isArray());

        mockMvc.perform(get("/api/v1/ai/history"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.success").value(true))
                .andExpect(jsonPath("$.data", hasSize(greaterThanOrEqualTo(1))));
    }

    @Test
    void demoCollectionSavedRequestsAreProtectedAndClearHistoryRequiresConfirm() throws Exception {
        // Cannot add saved request into protected demo collection (id=1)
        mockMvc.perform(post("/api/v1/collections/requests")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "collectionId": 1,
                                  "name": "Mutate Demo",
                                  "method": "GET",
                                  "url": "https://example.com/api"
                                }
                                """))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("DEMO_COLLECTION_PROTECTED"));

        // Cannot delete pre-seeded demo saved request (id=1)
        mockMvc.perform(delete("/api/v1/collections/requests/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.error.code").value("DEMO_COLLECTION_PROTECTED"));

        // Purging all history without confirm=true is rejected
        mockMvc.perform(delete("/api/v1/history"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));
    }

    @Test
    void analyticsSupportsTimeRangesAndSuggestionsHandleVolatileTimestamps() throws Exception {
        mockMvc.perform(get("/api/v1/analytics/summary?range=24h"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.range").value("24h"));

        mockMvc.perform(get("/api/v1/analytics/summary?range=invalid"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error.code").value("BAD_REQUEST"));

        mockMvc.perform(post("/api/v1/tests/generate-suggestions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "name": "Users",
                                  "url": "https://api.example.com/users",
                                  "method": "GET",
                                  "statusCode": 200,
                                  "durationMs": 50,
                                  "responseHeaders": {"Content-Type": "application/json"},
                                  "responseBody": "{\\"status\\":\\"success\\",\\"serverTime\\":\\"2026-12-10T09:00:00Z\\"}"
                                }
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.suggestedAssertions[?(@.targetProperty=='$.serverTime')].type").value(hasItem("JSON_EXISTS")));
    }
}
