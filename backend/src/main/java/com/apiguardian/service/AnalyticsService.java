package com.apiguardian.service;

import com.apiguardian.dto.AnalyticsSummaryDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.repository.RequestHistoryRepository;
import com.apiguardian.repository.TestRunRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;

import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Service
public class AnalyticsService {

    private final RequestHistoryRepository historyRepository;
    private final TestRunRepository testRunRepository;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd").withZone(ZoneId.systemDefault());

    public AnalyticsService(RequestHistoryRepository historyRepository, TestRunRepository testRunRepository) {
        this.historyRepository = historyRepository;
        this.testRunRepository = testRunRepository;
    }

    public AnalyticsSummaryDto getAnalyticsSummary() {
        AnalyticsSummaryDto summary = new AnalyticsSummaryDto();
        long totalRequests = historyRepository.count();
        long failedRequests = historyRepository.countByErrorTrue();
        long passedRequests = totalRequests - failedRequests;

        summary.setTotalRequests(totalRequests);
        summary.setFailedCount(failedRequests);

        double passRate = totalRequests > 0 ? ((double) passedRequests / totalRequests) * 100.0 : 100.0;
        summary.setPassRate(Math.round(passRate * 10.0) / 10.0);

        Double avgTime = historyRepository.getAverageResponseTime();
        summary.setAvgResponseTimeMs(avgTime != null ? Math.round(avgTime * 10.0) / 10.0 : 0.0);

        // Compute median from the most recent 100 records
        List<RequestHistory> recent = historyRepository.findTop100ByOrderByCreatedAtDesc();
        if (!recent.isEmpty()) {
            List<Long> times = recent.stream().map(RequestHistory::getResponseTimeMs).sorted().toList();
            double median = times.size() % 2 == 1
                    ? times.get(times.size() / 2)
                    : (times.get(times.size() / 2 - 1) + times.get(times.size() / 2)) / 2.0;
            summary.setMedianResponseTimeMs(Math.round(median * 10.0) / 10.0);
        } else {
            summary.setMedianResponseTimeMs(0.0);
        }

        // Status code distribution
        Map<String, Long> statusDist = new LinkedHashMap<>();
        List<Object[]> statusRows = historyRepository.getStatusCodeCounts();
        for (Object[] row : statusRows) {
            if (row[0] != null && row[1] != null) {
                statusDist.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
            }
        }
        summary.setStatusDistribution(statusDist);

        // Method distribution
        Map<String, Long> methodDist = new LinkedHashMap<>();
        List<Object[]> methodRows = historyRepository.getMethodCounts();
        for (Object[] row : methodRows) {
            if (row[0] != null && row[1] != null) {
                methodDist.put(String.valueOf(row[0]), ((Number) row[1]).longValue());
            }
        }
        summary.setMethodDistribution(methodDist);

        // Slowest endpoints
        List<AnalyticsSummaryDto.SlowEndpointDto> slowest = new ArrayList<>();
        List<Object[]> slowRows = historyRepository.getSlowestEndpoints(PageRequest.of(0, 5));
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

        // Timeline: Group recent records by day
        Map<String, List<RequestHistory>> byDate = recent.stream()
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
}
