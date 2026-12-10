package com.apiguardian.dto;

import java.time.Instant;
import java.util.List;

public class AiAnalysisHistoryDto {
    private Long id;
    private Integer statusCode;
    private String errorMessage;
    private String requestUrl;
    private String providerUsed;
    private String summary;
    private List<String> likelyCauses;
    private List<String> suggestedFixes;
    private String beginnerExplanation;
    private RequestExecutionDto correctedRequest;
    private List<TestAssertionDto> suggestedAssertions;
    private Double confidenceScore;
    private Instant createdAt;

    public AiAnalysisHistoryDto() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Integer getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(Integer statusCode) {
        this.statusCode = statusCode;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public String getRequestUrl() {
        return requestUrl;
    }

    public void setRequestUrl(String requestUrl) {
        this.requestUrl = requestUrl;
    }

    public String getProviderUsed() {
        return providerUsed;
    }

    public void setProviderUsed(String providerUsed) {
        this.providerUsed = providerUsed;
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

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }
}
