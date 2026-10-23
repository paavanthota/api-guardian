package com.apiguardian.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.List;
import java.util.Map;

public class TestCaseDto {
    private Long id;
    private Long testSuiteId;

    @NotBlank(message = "Test case name is required")
    private String name;

    @NotBlank(message = "Method is required")
    @Pattern(regexp = "^(GET|POST|PUT|PATCH|DELETE)$", message = "Invalid HTTP method")
    private String method;

    @NotBlank(message = "URL is required")
    private String url;

    private Map<String, String> headers;
    private Map<String, String> queryParams;
    private String body;
    private int executionOrder;
    private List<TestAssertionDto> assertions;

    public TestCaseDto() {}

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTestSuiteId() {
        return testSuiteId;
    }

    public void setTestSuiteId(Long testSuiteId) {
        this.testSuiteId = testSuiteId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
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

    public int getExecutionOrder() {
        return executionOrder;
    }

    public void setExecutionOrder(int executionOrder) {
        this.executionOrder = executionOrder;
    }

    public List<TestAssertionDto> getAssertions() {
        return assertions;
    }

    public void setAssertions(List<TestAssertionDto> assertions) {
        this.assertions = assertions;
    }
}
