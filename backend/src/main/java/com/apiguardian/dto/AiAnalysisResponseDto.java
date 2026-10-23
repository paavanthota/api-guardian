package com.apiguardian.dto;

import java.util.List;

public class AiAnalysisResponseDto {
    private String providerUsed;
    private boolean fallbackActive;
    private String summary;
    private List<String> likelyCauses;
    private List<String> suggestedFixes;
    private String beginnerExplanation;
    private RequestExecutionDto correctedRequest;
    private List<TestAssertionDto> suggestedAssertions;
    private Double confidenceScore;
    private String confidenceDisclaimer;

    public AiAnalysisResponseDto() {}

    public String getProviderUsed() {
        return providerUsed;
    }

    public void setProviderUsed(String providerUsed) {
        this.providerUsed = providerUsed;
    }

    public boolean isFallbackActive() {
        return fallbackActive;
    }

    public void setFallbackActive(boolean fallbackActive) {
        this.fallbackActive = fallbackActive;
    }

    public String getSummary() {
        return summary;
    }

    public void setSummary(String summary) {
        this.summary = summary;
    }

    public List<String> getLikelyCauses() {
        return likelyCauses;
    }

    public void setLikelyCauses(List<String> likelyCauses) {
        this.likelyCauses = likelyCauses;
    }

    public List<String> getSuggestedFixes() {
        return suggestedFixes;
    }

    public void setSuggestedFixes(List<String> suggestedFixes) {
        this.suggestedFixes = suggestedFixes;
    }

    public String getBeginnerExplanation() {
        return beginnerExplanation;
    }

    public void setBeginnerExplanation(String beginnerExplanation) {
        this.beginnerExplanation = beginnerExplanation;
    }

    public RequestExecutionDto getCorrectedRequest() {
        return correctedRequest;
    }

    public void setCorrectedRequest(RequestExecutionDto correctedRequest) {
        this.correctedRequest = correctedRequest;
    }

    public List<TestAssertionDto> getSuggestedAssertions() {
        return suggestedAssertions;
    }

    public void setSuggestedAssertions(List<TestAssertionDto> suggestedAssertions) {
        this.suggestedAssertions = suggestedAssertions;
    }

    public Double getConfidenceScore() {
        return confidenceScore;
    }

    public void setConfidenceScore(Double confidenceScore) {
        this.confidenceScore = confidenceScore;
    }

    public String getConfidenceDisclaimer() {
        return confidenceDisclaimer;
    }

    public void setConfidenceDisclaimer(String confidenceDisclaimer) {
        this.confidenceDisclaimer = confidenceDisclaimer;
    }
}
