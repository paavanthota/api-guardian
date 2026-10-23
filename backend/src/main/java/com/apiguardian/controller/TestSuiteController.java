package com.apiguardian.controller;

import com.apiguardian.dto.*;
import com.apiguardian.service.TestEngineService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/tests")
public class TestSuiteController {

    private final TestEngineService testEngineService;

    public TestSuiteController(TestEngineService testEngineService) {
        this.testEngineService = testEngineService;
    }

    @GetMapping("/suites")
    public ResponseEntity<ApiResponse<List<TestSuiteDto>>> getAllSuites() {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.getAllSuites()));
    }

    @GetMapping("/suites/{id}")
    public ResponseEntity<ApiResponse<TestSuiteDto>> getSuiteById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.getSuiteById(id)));
    }

    @PostMapping("/suites")
    public ResponseEntity<ApiResponse<TestSuiteDto>> createSuite(@Valid @RequestBody TestSuiteDto dto) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.createSuite(dto)));
    }

    @DeleteMapping("/suites/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteSuite(@PathVariable Long id) {
        testEngineService.deleteSuite(id);
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true, "id", id)));
    }

    @PostMapping("/suites/{id}/cases")
    public ResponseEntity<ApiResponse<TestCaseDto>> addTestCase(@PathVariable Long id, @Valid @RequestBody TestCaseDto caseDto) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.addTestCase(id, caseDto)));
    }

    @DeleteMapping("/cases/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteTestCase(@PathVariable Long id) {
        testEngineService.deleteTestCase(id);
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true, "id", id)));
    }

    @PostMapping("/suites/{id}/run")
    public ResponseEntity<ApiResponse<TestRunResultDto>> runSuite(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.runTestSuite(id)));
    }

    @GetMapping("/runs")
    public ResponseEntity<ApiResponse<Page<TestRunResultDto>>> getTestRuns(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size
    ) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.getTestRuns(page, size)));
    }

    @GetMapping("/runs/{id}")
    public ResponseEntity<ApiResponse<TestRunResultDto>> getTestRunById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.getTestRunById(id)));
    }

    @PostMapping("/generate-suggestions")
    public ResponseEntity<ApiResponse<GenerateTestsResponseDto>> generateSuggestions(@RequestBody GenerateTestsRequestDto req) {
        return ResponseEntity.ok(ApiResponse.success(testEngineService.generateTestSuggestions(req)));
    }
}
