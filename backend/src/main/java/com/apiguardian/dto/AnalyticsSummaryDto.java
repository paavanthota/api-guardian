package com.apiguardian.dto;

import java.util.List;
import java.util.Map;

public class AnalyticsSummaryDto {
    private String range;
    private long totalRequests;
    private double passRate;
    private long failedCount;
    private double avgResponseTimeMs;
    private double medianResponseTimeMs;
    private long totalTestRuns;
    private long totalAssertionsEvaluated;
    private long totalAssertionsPassed;
    private double assertionPassRate;
    private Map<String, Long> statusDistribution;
    private Map<String, Long> methodDistribution;
    private List<SlowEndpointDto> slowestEndpoints;
    private List<TimelinePointDto> timeline;

    public AnalyticsSummaryDto() {}

    public String getRange() {
        return range;
    }

    public void setRange(String range) {
        this.range = range;
    }

    public long getTotalRequests() {
        return totalRequests;
    }

    public void setTotalRequests(long totalRequests) {
        this.totalRequests = totalRequests;
    }

    public double getPassRate() {
        return passRate;
    }

    public void setPassRate(double passRate) {
        this.passRate = passRate;
    }

    public long getFailedCount() {
        return failedCount;
    }

    public void setFailedCount(long failedCount) {
        this.failedCount = failedCount;
    }

    public double getAvgResponseTimeMs() {
        return avgResponseTimeMs;
    }

    public void setAvgResponseTimeMs(double avgResponseTimeMs) {
        this.avgResponseTimeMs = avgResponseTimeMs;
    }

    public double getMedianResponseTimeMs() {
        return medianResponseTimeMs;
    }

    public void setMedianResponseTimeMs(double medianResponseTimeMs) {
        this.medianResponseTimeMs = medianResponseTimeMs;
    }

    public long getTotalTestRuns() {
        return totalTestRuns;
    }

    public void setTotalTestRuns(long totalTestRuns) {
        this.totalTestRuns = totalTestRuns;
    }

    public long getTotalAssertionsEvaluated() {
        return totalAssertionsEvaluated;
    }

    public void setTotalAssertionsEvaluated(long totalAssertionsEvaluated) {
        this.totalAssertionsEvaluated = totalAssertionsEvaluated;
    }

    public long getTotalAssertionsPassed() {
        return totalAssertionsPassed;
    }

    public void setTotalAssertionsPassed(long totalAssertionsPassed) {
        this.totalAssertionsPassed = totalAssertionsPassed;
    }

    public double getAssertionPassRate() {
        return assertionPassRate;
    }

    public void setAssertionPassRate(double assertionPassRate) {
        this.assertionPassRate = assertionPassRate;
    }

    public Map<String, Long> getStatusDistribution() {
        return statusDistribution;
    }

    public void setStatusDistribution(Map<String, Long> statusDistribution) {
        this.statusDistribution = statusDistribution;
    }

    public Map<String, Long> getMethodDistribution() {
        return methodDistribution;
    }

    public void setMethodDistribution(Map<String, Long> methodDistribution) {
        this.methodDistribution = methodDistribution;
    }

    public List<SlowEndpointDto> getSlowestEndpoints() {
        return slowestEndpoints;
    }

    public void setSlowestEndpoints(List<SlowEndpointDto> slowestEndpoints) {
        this.slowestEndpoints = slowestEndpoints;
    }

    public List<TimelinePointDto> getTimeline() {
        return timeline;
    }

    public void setTimeline(List<TimelinePointDto> timeline) {
        this.timeline = timeline;
    }

    public static class SlowEndpointDto {
        private String url;
        private String method;
        private double avgTimeMs;
        private long count;

        public SlowEndpointDto() {}

        public SlowEndpointDto(String url, String method, double avgTimeMs, long count) {
            this.url = url;
            this.method = method;
            this.avgTimeMs = avgTimeMs;
            this.count = count;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public String getMethod() {
            return method;
        }

        public void setMethod(String method) {
            this.method = method;
        }

        public double getAvgTimeMs() {
            return avgTimeMs;
        }

        public void setAvgTimeMs(double avgTimeMs) {
            this.avgTimeMs = avgTimeMs;
        }

        public long getCount() {
            return count;
        }

        public void setCount(long count) {
            this.count = count;
        }
    }

    public static class TimelinePointDto {
        private String date;
        private long total;
        private long passed;
        private long failed;
        private double avgTimeMs;

        public TimelinePointDto() {}

        public TimelinePointDto(String date, long total, long passed, long failed, double avgTimeMs) {
            this.date = date;
            this.total = total;
            this.passed = passed;
            this.failed = failed;
            this.avgTimeMs = avgTimeMs;
        }

        public String getDate() {
            return date;
        }

        public void setDate(String date) {
            this.date = date;
        }

        public long getTotal() {
            return total;
        }

        public void setTotal(long total) {
            this.total = total;
        }

        public long getPassed() {
            return passed;
        }

        public void setPassed(long passed) {
            this.passed = passed;
        }

        public long getFailed() {
            return failed;
        }

        public void setFailed(long failed) {
            this.failed = failed;
        }

        public double getAvgTimeMs() {
            return avgTimeMs;
        }

        public void setAvgTimeMs(double avgTimeMs) {
            this.avgTimeMs = avgTimeMs;
        }
    }
}
