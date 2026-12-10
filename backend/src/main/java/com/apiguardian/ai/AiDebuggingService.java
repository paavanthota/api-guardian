package com.apiguardian.ai;

import com.apiguardian.dto.AiAnalysisHistoryDto;
import com.apiguardian.dto.AiAnalysisRequestDto;
import com.apiguardian.dto.AiAnalysisResponseDto;

import java.util.Collections;
import java.util.List;

public interface AiDebuggingService {
    AiAnalysisResponseDto analyzeFailure(AiAnalysisRequestDto request);
    boolean isFallbackActive();
    String getProviderName();

    default List<AiAnalysisHistoryDto> getRecentAnalyses() {
        return Collections.emptyList();
    }
}
