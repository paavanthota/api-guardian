package com.apiguardian.ai;

import com.apiguardian.dto.AiAnalysisRequestDto;
import com.apiguardian.dto.AiAnalysisResponseDto;
import com.apiguardian.entity.AiAnalysisHistory;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.AiAnalysisHistoryRepository;
import com.apiguardian.security.SensitiveDataSanitizer;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;

@Service
@Primary
public class PrimaryAiDebuggingService implements AiDebuggingService {

    private static final Logger log = LoggerFactory.getLogger(PrimaryAiDebuggingService.class);

    private final AiDebuggingService fallbackService;
    private final SensitiveDataSanitizer sanitizer;
    private final AiAnalysisHistoryRepository historyRepository;
    private final EntityDtoMapper mapper;
    private final ObjectMapper objectMapper;

    @Value("${app.ai.provider:FALLBACK_RULE_BASED}")
    private String providerConfig;

    @Value("${app.ai.api-key:}")
    private String apiKey;

    @Value("${app.ai.model:gpt-4o-mini}")
    private String model;

    @Value("${app.ai.api-url:https://api.openai.com/v1/chat/completions}")
    private String apiUrl;

    @Value("${app.ai.timeout-ms:10000}")
    private int timeoutMs;

    private final HttpClient httpClient;

    public PrimaryAiDebuggingService(
            @Qualifier("ruleBasedDebuggingService") AiDebuggingService fallbackService,
            SensitiveDataSanitizer sanitizer,
            AiAnalysisHistoryRepository historyRepository,
            EntityDtoMapper mapper,
            ObjectMapper objectMapper) {
        this.fallbackService = fallbackService;
        this.sanitizer = sanitizer;
        this.historyRepository = historyRepository;
        this.mapper = mapper;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Override
    public boolean isFallbackActive() {
        return apiKey == null || apiKey.trim().isEmpty() || "FALLBACK_RULE_BASED".equalsIgnoreCase(providerConfig);
    }

    @Override
    public String getProviderName() {
        if (isFallbackActive()) {
            return "FALLBACK_RULE_BASED";
        }
        return providerConfig + " (" + model + ")";
    }

    @Override
    public AiAnalysisResponseDto analyzeFailure(AiAnalysisRequestDto request) {
        // Redact secrets, auth tokens, passwords before processing
        AiAnalysisRequestDto sanitizedReq = new AiAnalysisRequestDto();
        sanitizedReq.setStatusCode(request.getStatusCode());
        sanitizedReq.setErrorMessage(sanitizer.sanitizeBody(request.getErrorMessage()));
        sanitizedReq.setMethod(request.getMethod());
        sanitizedReq.setUrl(request.getUrl());
        sanitizedReq.setRequestHeaders(sanitizer.sanitizeHeaders(request.getRequestHeaders()));
        sanitizedReq.setRequestBody(sanitizer.sanitizeBody(request.getRequestBody()));
        sanitizedReq.setResponseBody(sanitizer.sanitizeBody(request.getResponseBody()));
        sanitizedReq.setBeginnerFriendly(request.isBeginnerFriendly());

        AiAnalysisResponseDto result;

        if (isFallbackActive()) {
            log.info("No AI API key configured. Executing deterministic rule-based debugging fallback.");
            result = fallbackService.analyzeFailure(sanitizedReq);
        } else {
            try {
                result = callExternalAiProvider(sanitizedReq);
            } catch (Exception e) {
                log.warn("External AI provider call failed ({}). Falling back to rule-based engine: {}", providerConfig, e.getMessage());
                result = fallbackService.analyzeFailure(sanitizedReq);
                result.setConfidenceDisclaimer(
                        "Fallback Active: Live AI provider call failed (" + e.getMessage() + "). Diagnostic hypotheses generated via local rule-based fallback engine."
                );
            }
        }

        // Persist to ai_analysis_history
        saveAnalysisHistory(sanitizedReq, result);

        return result;
    }

    private AiAnalysisResponseDto callExternalAiProvider(AiAnalysisRequestDto req) throws Exception {
        String prompt = "You are an expert API debugging architect and mentor. Analyze this HTTP failure:\n"
                + "Method: " + req.getMethod() + "\n"
                + "URL: " + req.getUrl() + "\n"
                + "Status Code: " + req.getStatusCode() + "\n"
                + "Error: " + req.getErrorMessage() + "\n"
                + "Response: " + req.getResponseBody() + "\n\n"
                + "Respond strictly in JSON matching this schema: \n"
                + "{\n"
                + "  \"summary\": \"Short summary of what failed\",\n"
                + "  \"likelyCauses\": [\"cause 1\", \"cause 2\"],\n"
                + "  \"suggestedFixes\": [\"fix 1\", \"fix 2\"],\n"
                + "  \"beginnerExplanation\": \"Simple analogy explaining concept to a junior developer\",\n"
                + "  \"confidenceScore\": 0.95\n"
                + "}";

        Map<String, Object> body = Map.of(
                "model", model,
                "messages", List.of(
                        Map.of("role", "system", "content", "You are an API testing and debugging assistant. Never output markdown around the JSON."),
                        Map.of("role", "user", "content", prompt)
                ),
                "temperature", 0.2
        );

        String jsonPayload = objectMapper.writeValueAsString(body);

        HttpRequest httpRequest = HttpRequest.newBuilder()
                .uri(URI.create(apiUrl))
                .header("Content-Type", "application/json")
                .header("Authorization", "Bearer " + apiKey)
                .timeout(Duration.ofMillis(timeoutMs))
                .POST(HttpRequest.BodyPublishers.ofString(jsonPayload))
                .build();

        HttpResponse<String> response = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());

        if (response.statusCode() >= 400) {
            throw new RuntimeException("AI provider returned HTTP " + response.statusCode() + ": " + response.body());
        }

        JsonNode root = objectMapper.readTree(response.body());
        String content = root.path("choices").path(0).path("message").path("content").asText();

        // Parse structured output
        JsonNode parsed = objectMapper.readTree(content);

        AiAnalysisResponseDto dto = new AiAnalysisResponseDto();
        dto.setProviderUsed(providerConfig + " (" + model + ")");
        dto.setFallbackActive(false);
        dto.setSummary(parsed.path("summary").asText("Failure Analysis"));
        dto.setBeginnerExplanation(parsed.path("beginnerExplanation").asText(""));
        dto.setConfidenceScore(parsed.path("confidenceScore").asDouble(0.85));
        dto.setConfidenceDisclaimer("Analysis generated by " + providerConfig + " model " + model + ". Verify against actual API specification before implementing fixes in production.");

        List<String> causes = new java.util.ArrayList<>();
        parsed.path("likelyCauses").forEach(n -> causes.add(n.asText()));
        dto.setLikelyCauses(causes);

        List<String> fixes = new java.util.ArrayList<>();
        parsed.path("suggestedFixes").forEach(n -> fixes.add(n.asText()));
        dto.setSuggestedFixes(fixes);

        return dto;
    }

    private void saveAnalysisHistory(AiAnalysisRequestDto req, AiAnalysisResponseDto res) {
        try {
            AiAnalysisHistory entity = new AiAnalysisHistory();
            entity.setStatusCode(req.getStatusCode());
            entity.setErrorMessage(req.getErrorMessage());
            entity.setRequestUrl(req.getUrl());
            entity.setProviderUsed(res.getProviderUsed());
            entity.setSummary(res.getSummary());
            entity.setLikelyCausesJson(mapper.toJson(res.getLikelyCauses()));
            entity.setSuggestedFixesJson(mapper.toJson(res.getSuggestedFixes()));
            entity.setBeginnerExplanation(res.getBeginnerExplanation());
            entity.setCorrectedRequestJson(mapper.toJson(res.getCorrectedRequest()));
            entity.setSuggestedAssertionsJson(mapper.toJson(res.getSuggestedAssertions()));
            entity.setConfidenceScore(res.getConfidenceScore());
            historyRepository.save(entity);
        } catch (Exception e) {
            log.warn("Failed to persist AI analysis history: {}", e.getMessage());
        }
    }
}
