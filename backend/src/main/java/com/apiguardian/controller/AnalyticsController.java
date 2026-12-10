package com.apiguardian.controller;

import com.apiguardian.dto.AnalyticsSummaryDto;
import com.apiguardian.dto.ApiResponse;
import com.apiguardian.service.AnalyticsService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {

    private final AnalyticsService analyticsService;

    public AnalyticsController(AnalyticsService analyticsService) {
        this.analyticsService = analyticsService;
    }

    @GetMapping("/summary")
    public ResponseEntity<ApiResponse<AnalyticsSummaryDto>> getSummary(
            @RequestParam(defaultValue = "all") String range
    ) {
        return ResponseEntity.ok(ApiResponse.success(analyticsService.getAnalyticsSummary(range)));
    }
}
