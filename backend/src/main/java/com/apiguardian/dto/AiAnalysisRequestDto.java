package com.apiguardian.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Size;
import java.util.Map;

public class AiAnalysisRequestDto {
    @Min(value = 100, message = "Status code must be >= 100")
    @Max(value = 599, message = "Status code must be <= 599")
    private Integer statusCode;

    @Size(max = 5000, message = "Error message must not exceed 5000 characters")
    private String errorMessage;

    @Size(max = 16, message = "HTTP method must not exceed 16 characters")
    private String method;

    @Size(max = 2048, message = "URL must not exceed 2048 characters")
    private String url;
    private Map<String, String> requestHeaders;
    private String requestBody;
    private String responseBody;
    private boolean beginnerFriendly = true;

    public AiAnalysisRequestDto() {}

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

    public Map<String, String> getRequestHeaders() {
        return requestHeaders;
    }

    public void setRequestHeaders(Map<String, String> requestHeaders) {
        this.requestHeaders = requestHeaders;
    }

    public String getRequestBody() {
        return requestBody;
    }

    public void setRequestBody(String requestBody) {
        this.requestBody = requestBody;
    }

    public String getResponseBody() {
        return responseBody;
    }

    public void setResponseBody(String responseBody) {
        this.responseBody = responseBody;
    }

    public boolean isBeginnerFriendly() {
        return beginnerFriendly;
    }

    public void setBeginnerFriendly(boolean beginnerFriendly) {
        this.beginnerFriendly = beginnerFriendly;
    }
}
