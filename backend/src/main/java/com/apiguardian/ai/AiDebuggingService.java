package com.apiguardian.ai;

import com.apiguardian.dto.AiAnalysisRequestDto;
import com.apiguardian.dto.AiAnalysisResponseDto;

public interface AiDebuggingService {
    AiAnalysisResponseDto analyzeFailure(AiAnalysisRequestDto request);
    boolean isFallbackActive();
    String getProviderName();
}
