package com.apiguardian.dto;

import java.time.Instant;
import java.util.List;

public class HealthCheckDto {
    private String status;
    private String backend;
    private String database;
    private String databaseProduct;
    private String aiProvider;
    private boolean aiFallbackActive;
    private boolean aiConfigured;
    private String aiStatus;
    private boolean loopbackTestingAllowed;
    private boolean authRequired;
    private boolean adminAuthRequired;
    private boolean rateLimitEnabled;
    private String flywayVersion;
    private List<Integer> allowedPorts;
    private String mockBaseUrl;
    private String version;
    private Instant timestamp;

    public HealthCheckDto() {
        this.timestamp = Instant.now();
    }

    public HealthCheckDto(String status, String database, String aiProvider, boolean aiFallbackActive, boolean loopbackTestingAllowed, String version) {
        this.status = status;
        this.backend = "UP";
        this.database = database;
        this.aiProvider = aiProvider;
        this.aiFallbackActive = aiFallbackActive;
        this.aiConfigured = !aiFallbackActive;
        this.aiStatus = aiFallbackActive ? "FALLBACK_RULE_BASED" : "LIVE_LLM";
        this.loopbackTestingAllowed = loopbackTestingAllowed;
        this.version = version;
        this.timestamp = Instant.now();
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getBackend() {
        return backend;
    }

    public void setBackend(String backend) {
        this.backend = backend;
    }

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
    }

    public String getDatabaseProduct() {
        return databaseProduct;
    }

    public void setDatabaseProduct(String databaseProduct) {
        this.databaseProduct = databaseProduct;
    }

    public String getAiProvider() {
        return aiProvider;
    }

    public void setAiProvider(String aiProvider) {
        this.aiProvider = aiProvider;
    }

    public boolean isAiFallbackActive() {
        return aiFallbackActive;
    }

    public void setAiFallbackActive(boolean aiFallbackActive) {
        this.aiFallbackActive = aiFallbackActive;
    }

    public boolean isAiConfigured() {
        return aiConfigured;
    }

    public void setAiConfigured(boolean aiConfigured) {
        this.aiConfigured = aiConfigured;
    }

    public String getAiStatus() {
        return aiStatus;
    }

    public void setAiStatus(String aiStatus) {
        this.aiStatus = aiStatus;
    }

    public boolean isLoopbackTestingAllowed() {
        return loopbackTestingAllowed;
    }

    public void setLoopbackTestingAllowed(boolean loopbackTestingAllowed) {
        this.loopbackTestingAllowed = loopbackTestingAllowed;
    }

    public boolean isAuthRequired() {
        return authRequired;
    }

    public void setAuthRequired(boolean authRequired) {
        this.authRequired = authRequired;
    }

    public boolean isAdminAuthRequired() {
        return adminAuthRequired;
    }

    public void setAdminAuthRequired(boolean adminAuthRequired) {
        this.adminAuthRequired = adminAuthRequired;
    }

    public boolean isRateLimitEnabled() {
        return rateLimitEnabled;
    }

    public void setRateLimitEnabled(boolean rateLimitEnabled) {
        this.rateLimitEnabled = rateLimitEnabled;
    }

    public String getFlywayVersion() {
        return flywayVersion;
    }

    public void setFlywayVersion(String flywayVersion) {
        this.flywayVersion = flywayVersion;
    }

    public List<Integer> getAllowedPorts() {
        return allowedPorts;
    }

    public void setAllowedPorts(List<Integer> allowedPorts) {
        this.allowedPorts = allowedPorts;
    }

    public String getMockBaseUrl() {
        return mockBaseUrl;
    }

    public void setMockBaseUrl(String mockBaseUrl) {
        this.mockBaseUrl = mockBaseUrl;
    }

    public String getVersion() {
        return version;
    }

    public void setVersion(String version) {
        this.version = version;
    }

    public Instant getTimestamp() {
        return timestamp;
    }

    public void setTimestamp(Instant timestamp) {
        this.timestamp = timestamp;
    }
}
