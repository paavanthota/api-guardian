package com.apiguardian.service;

import com.apiguardian.dto.AnalyticsSummaryDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.repository.RequestHistoryRepository;
import com.apiguardian.repository.TestRunRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final RequestHistoryRepository historyRepository;
    private final TestRunRepository testRunRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneOffset.UTC);

    public AnalyticsService(RequestHistoryRepository historyRepository, TestRunRepository testRunRepository) {
        this.historyRepository = historyRepository;
        this.testRunRepository = testRunRepository;
    }

    public AnalyticsSummaryDto getAnalyticsSummary() {
        return getAnalyticsSummary("all");
    }

    public AnalyticsSummaryDto getAnalyticsSummary(String range) {
        String normalizedRange = (range == null || range.isBlank()) ? "all" : range.trim().toLowerCase(Locale.ROOT);
        Instant since = resolveCutoff(normalizedRange);

        AnalyticsSummaryDto summary = new AnalyticsSummaryDto();
        summary.setRange(normalizedRange);

        long totalRequests = historyRepository.countSince(since);
        long failedRequests = historyRepository.countErrorsSince(since);
        long passedRequests = totalRequests - failedRequests;

        summary.setTotalRequests(totalRequests);
        summary.setFailedCount(failedRequests);

        double passRate = totalRequests > 0 ? ((double) passedRequests / totalRequests) * 100.0 : 0.0;
        summary.setPassRate(Math.round(passRate * 10.0) / 10.0);

        Double avgTime = historyRepository.getAverageResponseTimeSince(since);
        summary.setAvgResponseTimeMs(avgTime != null ? Math.round(avgTime * 10.0) / 10.0 : 0.0);

        // Compute median and timeline consistently across the selected range
        List<RequestHistory> records = historyRepository.findForAnalyticsSince(since);
        if (!records.isEmpty()) {
            List<Long> times = records.stream().map(RequestHistory::getResponseTimeMs).sorted().toList();
            double median = times.size() % 2 == 1
                    ? times.get(times.size() / 2)
                    : (times.get(times.size() / 2 - 1) + times.get(times.size() / 2)) / 2.0;
            summary.setMedianResponseTimeMs(Math.round(median * 10.0) / 10.0);
        } else {
            summary.setMedianResponseTimeMs(0.0);
        }

        // Test suite run metrics
        long totalRuns = testRunRepository.getTotalRunsSince(since);
        Long totalAssertions = testRunRepository.getTotalAssertionsEvaluatedSince(since);
        Long passedAssertions = testRunRepository.getTotalAssertionsPassedSince(since);
        long evalCount = totalAssertions != null ? totalAssertions : 0L;
        long passAssertCount = passedAssertions != null ? passedAssertions : 0L;
        double assertionRate = evalCount > 0 ? ((double) passAssertCount / evalCount) * 100.0 : 0.0;
        summary.setTotalTestRuns(totalRuns);
        summary.setTotalAssertionsEvaluated(evalCount);
        summary.setTotalAssertionsPassed(passAssertCount);
        summary.setAssertionPassRate(Math.round(assertionRate * 10.0) / 10.0);

        // Status code distribution
        Map<String, Long> statusDist = new LinkedHashMap<>();
        List<Object[]> statusRows = historyRepository.getStatusCodeCountsSince(since);
        for (Object[] row : statusRows) {
            if (row[0] != null && row[1] != null) {
                statusDist.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
            }
        }
        summary.setStatusDistribution(statusDist);

        // Method distribution
        Map<String, Long> methodDist = new LinkedHashMap<>();
        List<Object[]> methodRows = historyRepository.getMethodCountsSince(since);
        for (Object[] row : methodRows) {
            if (row[0] != null && row[1] != null) {
                methodDist.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
            }
        }
        summary.setMethodDistribution(methodDist);

        // Slowest endpoints
        List<AnalyticsSummaryDto.SlowEndpointDto> slowest = new ArrayList<>();
        List<Object[]> slowRows = historyRepository.getSlowestEndpointsSince(since, PageRequest.of(0, 5));
        for (Object[] row : slowRows) {
            if (row != null && row.length >= 4) {
                String url = (String) row[0];
                String method = (String) row[1];
                double avgDuration = row[2] != null ? ((Number) row[2]).doubleValue() : 0.0;
                long count = row[3] != null ? ((Number) row[3]).longValue() : 0;
                slowest.add(new AnalyticsSummaryDto.SlowEndpointDto(url, method, Math.round(avgDuration * 10.0) / 10.0, count));
            }
        }
        summary.setSlowestEndpoints(slowest);

        // Timeline: Group records in range by UTC date
        Map<String, List<RequestHistory>> byDate = records.stream()
                .collect(Collectors.groupingBy(r -> DATE_FMT.format(r.getCreatedAt())));

        List<AnalyticsSummaryDto.TimelinePointDto> timeline = new ArrayList<>();
        byDate.forEach((date, items) -> {
            long total = items.size();
            long passed = items.stream().filter(r -> !r.isError()).count();
            long failed = total - passed;
            double avg = items.stream().mapToLong(RequestHistory::getResponseTimeMs).average().orElse(0.0);
            timeline.add(new AnalyticsSummaryDto.TimelinePointDto(date, total, passed, failed, Math.round(avg * 10.0) / 10.0));
        });

        timeline.sort(Comparator.comparing(AnalyticsSummaryDto.TimelinePointDto::getDate));
        summary.setTimeline(timeline);

        return summary;
    }

    private Instant resolveCutoff(String range) {
        Instant now = Instant.now();
        return switch (range) {
            case "24h" -> now.minus(Duration.ofHours(24));
            case "7d" -> now.minus(Duration.ofDays(7));
            case "30d" -> now.minus(Duration.ofDays(30));
            case "all" -> null;
            default -> throw new IllegalArgumentException("Invalid analytics time range '" + range + "'. Supported values: 24h, 7d, 30d, all.");
        };
    }
}
