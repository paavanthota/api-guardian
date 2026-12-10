package com.apiguardian.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.Map;

public class ResponseExecutionDto {
    private int statusCode;
    private String statusText;
    private Map<String, String> headers;
    private String body;
    private long durationMs;
    private long sizeBytes;
    private boolean isError;
    private String errorMessage;
    private Long historyId;

    public ResponseExecutionDto() {}

    public ResponseExecutionDto(int statusCode, String statusText, Map<String, String> headers, String body, long durationMs, long sizeBytes, boolean isError, String errorMessage) {
        this.statusCode = statusCode;
        this.statusText = statusText;
        this.headers = headers;
        this.body = body;
        this.durationMs = durationMs;
        this.sizeBytes = sizeBytes;
        this.isError = isError;
        this.errorMessage = errorMessage;
    }

    public int getStatusCode() {
        return statusCode;
    }

    public void setStatusCode(int statusCode) {
        this.statusCode = statusCode;
    }

    public String getStatusText() {
        return statusText;
    }

    public void setStatusText(String statusText) {
        this.statusText = statusText;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public long getDurationMs() {
        return durationMs;
    }

    public void setDurationMs(long durationMs) {
        this.durationMs = durationMs;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }

    @JsonProperty("isError")
    public boolean isError() {
        return isError;
    }

    @JsonProperty("isError")
    public void setError(boolean error) {
        isError = error;
    }

    public String getErrorMessage() {
        return errorMessage;
    }

    public void setErrorMessage(String errorMessage) {
        this.errorMessage = errorMessage;
    }

    public Long getHistoryId() {
        return historyId;
    }

    public void setHistoryId(Long historyId) {
        this.historyId = historyId;
    }
}
