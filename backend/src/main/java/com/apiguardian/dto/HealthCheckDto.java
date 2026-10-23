package com.apiguardian.dto;

import java.time.Instant;

public class HealthCheckDto {
    private String status;
    private String database;
    private String aiProvider;
    private boolean aiFallbackActive;
    private boolean loopbackTestingAllowed;
    private String version;
    private Instant timestamp;

    public HealthCheckDto() {
        this.timestamp = Instant.now();
    }

    public HealthCheckDto(String status, String database, String aiProvider, boolean aiFallbackActive, boolean loopbackTestingAllowed, String version) {
        this.status = status;
        this.database = database;
        this.aiProvider = aiProvider;
        this.aiFallbackActive = aiFallbackActive;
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

    public String getDatabase() {
        return database;
    }

    public void setDatabase(String database) {
        this.database = database;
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

    public boolean isLoopbackTestingAllowed() {
        return loopbackTestingAllowed;
    }

    public void setLoopbackTestingAllowed(boolean loopbackTestingAllowed) {
        this.loopbackTestingAllowed = loopbackTestingAllowed;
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
