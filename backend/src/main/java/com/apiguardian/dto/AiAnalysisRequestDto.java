package com.apiguardian.dto;

import java.util.Map;

public class AiAnalysisRequestDto {
    private Integer statusCode;
    private String errorMessage;
    private String method;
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
