package com.apiguardian.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.util.Map;

public class RequestExecutionDto {

    @NotBlank(message = "HTTP Method is required")
    @Pattern(regexp = "^(GET|POST|PUT|PATCH|DELETE|HEAD|OPTIONS)$", message = "Invalid HTTP method")
    private String method;

    @NotBlank(message = "Request URL is required")
    @Size(max = 2048, message = "Request URL must not exceed 2048 characters")
    private String url;

    private Map<String, String> headers;
    private Map<String, String> queryParams;
    private String body;

    @Min(value = 500, message = "Timeout must be at least 500 ms")
    @Max(value = 30000, message = "Timeout must not exceed 30000 ms")
    private Integer timeoutMs;

    public RequestExecutionDto() {}

    public RequestExecutionDto(String method, String url, Map<String, String> headers, Map<String, String> queryParams, String body, Integer timeoutMs) {
        this.method = method;
        this.url = url;
        this.headers = headers;
        this.queryParams = queryParams;
        this.body = body;
        this.timeoutMs = timeoutMs;
    }

    public String getMethod() {
        return method;
    }

    public void setMethod(String method) {
        this.method = method;
    }

    public String getUrl() {
        return url;
    }

    public void setUrl(String url) {
        this.url = url;
    }

    public Map<String, String> getHeaders() {
        return headers;
    }

    public void setHeaders(Map<String, String> headers) {
        this.headers = headers;
    }

    public Map<String, String> getQueryParams() {
        return queryParams;
    }

    public void setQueryParams(Map<String, String> queryParams) {
        this.queryParams = queryParams;
    }

    public String getBody() {
        return body;
    }

    public void setBody(String body) {
        this.body = body;
    }

    public Integer getTimeoutMs() {
        return timeoutMs;
    }

    public void setTimeoutMs(Integer timeoutMs) {
        this.timeoutMs = timeoutMs;
    }
}
