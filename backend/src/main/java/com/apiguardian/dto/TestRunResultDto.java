package com.apiguardian.dto;

import java.time.Instant;
import java.util.List;

public class TestRunResultDto {
    private Long id;
    private Long testSuiteId;
    private String suiteName;
    private int totalTests;
    private int passedTests;
    private int failedTests;
    private int totalAssertions;
    private int passedAssertions;
    private int failedAssertions;
    private long totalDurationMs;
    private String status; // PASSED, FAILED, ERROR
    private Instant createdAt;
    private List<TestAssertionResultDto> assertionResults;

    public TestRunResultDto() {}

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

    public String getSuiteName() {
        return suiteName;
    }

    public void setSuiteName(String suiteName) {
        this.suiteName = suiteName;
    }

    public int getTotalTests() {
        return totalTests;
    }

    public void setTotalTests(int totalTests) {
        this.totalTests = totalTests;
    }

    public int getPassedTests() {
        return passedTests;
    }

    public void setPassedTests(int passedTests) {
        this.passedTests = passedTests;
    }

    public int getFailedTests() {
        return failedTests;
    }

    public void setFailedTests(int failedTests) {
        this.failedTests = failedTests;
    }

    public int getTotalAssertions() {
        return totalAssertions;
    }

    public void setTotalAssertions(int totalAssertions) {
        this.totalAssertions = totalAssertions;
    }

    public int getPassedAssertions() {
        return passedAssertions;
    }

    public void setPassedAssertions(int passedAssertions) {
        this.passedAssertions = passedAssertions;
    }

    public int getFailedAssertions() {
        return failedAssertions;
    }

    public void setFailedAssertions(int failedAssertions) {
        this.failedAssertions = failedAssertions;
    }

    public long getTotalDurationMs() {
        return totalDurationMs;
    }

    public void setTotalDurationMs(long totalDurationMs) {
        this.totalDurationMs = totalDurationMs;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(Instant createdAt) {
        this.createdAt = createdAt;
    }

    public List<TestAssertionResultDto> getAssertionResults() {
        return assertionResults;
    }

    public void setAssertionResults(List<TestAssertionResultDto> assertionResults) {
        this.assertionResults = assertionResults;
    }
}
