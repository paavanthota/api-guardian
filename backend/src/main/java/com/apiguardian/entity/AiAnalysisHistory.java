package com.apiguardian.entity;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
@Table(name = "ai_analysis_history")
public class AiAnalysisHistory {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "status_code")
    private Integer statusCode;

    @Column(name = "error_message", columnDefinition = "TEXT")
    private String errorMessage;

    @Column(name = "request_url", length = 2048)
    private String requestUrl;

    @Column(name = "provider_used", nullable = false, length = 120)
    private String providerUsed;

    @Column(columnDefinition = "TEXT", nullable = false)
    private String summary;

    @Column(name = "likely_causes_json", columnDefinition = "TEXT")
    private String likelyCausesJson;

    @Column(name = "suggested_fixes_json", columnDefinition = "TEXT")
    private String suggestedFixesJson;

    @Column(name = "beginner_explanation", columnDefinition = "TEXT")
    private String beginnerExplanation;

    @Column(name = "corrected_request_json", columnDefinition = "TEXT")
    private String correctedRequestJson;

    @Column(name = "suggested_assertions_json", columnDefinition = "TEXT")
    private String suggestedAssertionsJson;

    @Column(name = "confidence_score")
    private Double confidenceScore;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @PrePersist
    protected void onCreate() {
        if (createdAt == null) {
            createdAt = Instant.now();
        }
    }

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

    public String getLikelyCausesJson() {
        return likelyCausesJson;
    }

    public void setLikelyCausesJson(String likelyCausesJson) {
        this.likelyCausesJson = likelyCausesJson;
    }

    public String getSuggestedFixesJson() {
        return suggestedFixesJson;
    }

    public void setSuggestedFixesJson(String suggestedFixesJson) {
        this.suggestedFixesJson = suggestedFixesJson;
    }

    public String getBeginnerExplanation() {
        return beginnerExplanation;
    }

    public void setBeginnerExplanation(String beginnerExplanation) {
        this.beginnerExplanation = beginnerExplanation;
    }

    public String getCorrectedRequestJson() {
        return correctedRequestJson;
    }

    public void setCorrectedRequestJson(String correctedRequestJson) {
        this.correctedRequestJson = correctedRequestJson;
    }

    public String getSuggestedAssertionsJson() {
        return suggestedAssertionsJson;
    }

    public void setSuggestedAssertionsJson(String suggestedAssertionsJson) {
        this.suggestedAssertionsJson = suggestedAssertionsJson;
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
