package com.apiguardian.entity;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "test_runs", indexes = {
        @Index(name = "idx_tr_created_at", columnList = "created_at DESC")
})
public class TestRun {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "test_suite_id")
    private TestSuite testSuite;

    @Column(name = "suite_name", nullable = false, length = 200)
    private String suiteName;

    @Column(name = "total_tests", nullable = false)
    private int totalTests = 0;

    @Column(name = "passed_tests", nullable = false)
    private int passedTests = 0;

    @Column(name = "failed_tests", nullable = false)
    private int failedTests = 0;

    @Column(name = "total_assertions", nullable = false)
    private int totalAssertions = 0;

    @Column(name = "passed_assertions", nullable = false)
    private int passedAssertions = 0;

    @Column(name = "failed_assertions", nullable = false)
    private int failedAssertions = 0;

    @Column(name = "total_duration_ms", nullable = false)
    private long totalDurationMs = 0;

    @Column(nullable = false, length = 20)
    private String status = "PASSED"; // PASSED, FAILED, RUNNING, ERROR

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt = Instant.now();

    @OneToMany(mappedBy = "testRun", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<TestAssertionResult> assertionResults = new ArrayList<>();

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

    public TestSuite getTestSuite() {
        return testSuite;
    }

    public void setTestSuite(TestSuite testSuite) {
        this.testSuite = testSuite;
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

    public List<TestAssertionResult> getAssertionResults() {
        return assertionResults;
    }

    public void setAssertionResults(List<TestAssertionResult> assertionResults) {
        this.assertionResults = assertionResults;
    }
}
