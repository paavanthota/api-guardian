package com.apiguardian.controller;

import com.apiguardian.ai.AiDebuggingService;
import com.apiguardian.dto.AiAnalysisRequestDto;
import com.apiguardian.dto.AiAnalysisResponseDto;
import com.apiguardian.dto.ApiResponse;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/ai")
public class AiController {

    private final AiDebuggingService aiDebuggingService;

    public AiController(AiDebuggingService aiDebuggingService) {
        this.aiDebuggingService = aiDebuggingService;
    }

    @PostMapping("/analyze")
    public ResponseEntity<ApiResponse<AiAnalysisResponseDto>> analyze(@RequestBody AiAnalysisRequestDto request) {
        AiAnalysisResponseDto response = aiDebuggingService.analyzeFailure(request);
        return ResponseEntity.ok(ApiResponse.success(response));
    }

    @GetMapping("/status")
    public ResponseEntity<ApiResponse<Map<String, Object>>> getStatus() {
        return ResponseEntity.ok(ApiResponse.success(Map.of(
                "provider", aiDebuggingService.getProviderName(),
                "fallbackActive", aiDebuggingService.isFallbackActive()
        )));
    }
}
