package com.apiguardian.service;

import com.apiguardian.dto.*;
import com.apiguardian.entity.*;
import com.apiguardian.exception.ResourceNotFoundException;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.*;
import com.jayway.jsonpath.JsonPath;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;

@Service
public class TestEngineService {

    private static final Logger log = LoggerFactory.getLogger(TestEngineService.class);

    private final TestSuiteRepository suiteRepository;
    private final TestCaseRepository caseRepository;
    private final TestAssertionRepository assertionRepository;
    private final TestRunRepository testRunRepository;
    private final TestAssertionResultRepository assertionResultRepository;
    private final HttpExecutionService httpExecutionService;
    private final EntityDtoMapper mapper;

    public TestEngineService(TestSuiteRepository suiteRepository,
                             TestCaseRepository caseRepository,
                             TestAssertionRepository assertionRepository,
                             TestRunRepository testRunRepository,
                             TestAssertionResultRepository assertionResultRepository,
                             HttpExecutionService httpExecutionService,
                             EntityDtoMapper mapper) {
        this.suiteRepository = suiteRepository;
        this.caseRepository = caseRepository;
        this.assertionRepository = assertionRepository;
        this.testRunRepository = testRunRepository;
        this.assertionResultRepository = assertionResultRepository;
        this.httpExecutionService = httpExecutionService;
        this.mapper = mapper;
    }

    public List<TestSuiteDto> getAllSuites() {
        return suiteRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(mapper::toTestSuiteDto)
                .toList();
    }

    public TestSuiteDto getSuiteById(Long id) {
        TestSuite suite = suiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", id));
        return mapper.toTestSuiteDto(suite);
    }

    @Transactional
    public TestSuiteDto createSuite(TestSuiteDto dto) {
        TestSuite suite = new TestSuite();
        suite.setName(dto.getName());
        suite.setDescription(dto.getDescription());
        TestSuite saved = suiteRepository.save(suite);

        if (dto.getTestCases() != null) {
            for (int i = 0; i < dto.getTestCases().size(); i++) {
                TestCaseDto cDto = dto.getTestCases().get(i);
                createTestCaseInternal(saved, cDto, i);
            }
        }
        return mapper.toTestSuiteDto(saved);
    }

    @Transactional
    public TestCaseDto addTestCase(Long suiteId, TestCaseDto caseDto) {
        TestSuite suite = suiteRepository.findById(suiteId)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", suiteId));
        int order = (int) caseRepository.countByTestSuiteId(suiteId);
        TestCase testCase = createTestCaseInternal(suite, caseDto, order);
        return mapper.toTestCaseDto(testCase);
    }

    private TestCase createTestCaseInternal(TestSuite suite, TestCaseDto dto, int order) {
        TestCase testCase = new TestCase();
        testCase.setTestSuite(suite);
        testCase.setName(dto.getName());
        testCase.setMethod(dto.getMethod());
        testCase.setUrl(dto.getUrl());
        testCase.setHeadersJson(mapper.toJson(dto.getHeaders()));
        testCase.setQueryParamsJson(mapper.toJson(dto.getQueryParams()));
        testCase.setBody(dto.getBody());
        testCase.setExecutionOrder(order);
        TestCase savedCase = caseRepository.save(testCase);

        if (dto.getAssertions() != null) {
            for (TestAssertionDto aDto : dto.getAssertions()) {
                TestAssertion assertion = new TestAssertion();
                assertion.setTestCase(savedCase);
                assertion.setType(aDto.getType());
                assertion.setTargetProperty(aDto.getTargetProperty());
                assertion.setOperator(aDto.getOperator());
                assertion.setExpectedValue(aDto.getExpectedValue());
                assertionRepository.save(assertion);
            }
        }
        return savedCase;
    }

    @Transactional
    public void deleteSuite(Long id) {
        if (!suiteRepository.existsById(id)) {
            throw new ResourceNotFoundException("TestSuite", id);
        }
        suiteRepository.deleteById(id);
    }

    @Transactional
    public void deleteTestCase(Long id) {
        if (!caseRepository.existsById(id)) {
            throw new ResourceNotFoundException("TestCase", id);
        }
        caseRepository.deleteById(id);
    }

    @Transactional
    public TestRunResultDto runTestSuite(Long suiteId) {
        TestSuite suite = suiteRepository.findById(suiteId)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", suiteId));

        List<TestCase> testCases = caseRepository.findByTestSuiteIdOrderByExecutionOrderAsc(suiteId);
        long startTotal = System.currentTimeMillis();

        TestRun testRun = new TestRun();
        testRun.setTestSuite(suite);
        testRun.setSuiteName(suite.getName());
        testRun.setTotalTests(testCases.size());
        testRun.setStatus("RUNNING");
        TestRun savedRun = testRunRepository.save(testRun);

        int passedTests = 0;
        int failedTests = 0;
        int totalAssertions = 0;
        int passedAssertions = 0;
        int failedAssertions = 0;

        List<TestAssertionResult> runResults = new ArrayList<>();

        for (TestCase tc : testCases) {
            RequestExecutionDto req = new RequestExecutionDto();
            req.setMethod(tc.getMethod());
            req.setUrl(tc.getUrl());
            req.setHeaders(mapper.parseMap(tc.getHeadersJson()));
            req.setQueryParams(mapper.parseMap(tc.getQueryParamsJson()));
            req.setBody(tc.getBody());

            ResponseExecutionDto resp = httpExecutionService.executeRequest(req);
            List<TestAssertion> assertions = assertionRepository.findByTestCaseId(tc.getId());

            boolean casePassed = true;
            for (TestAssertion assertion : assertions) {
                totalAssertions++;
                TestAssertionResult result = evaluateAssertion(savedRun, tc, assertion, resp);
                runResults.add(result);
                if (result.isPassed()) {
                    passedAssertions++;
                } else {
                    failedAssertions++;
                    casePassed = false;
                }
            }

            if (casePassed) {
                passedTests++;
            } else {
                failedTests++;
            }
        }

        assertionResultRepository.saveAll(runResults);

        long duration = System.currentTimeMillis() - startTotal;
        savedRun.setPassedTests(passedTests);
        savedRun.setFailedTests(failedTests);
        savedRun.setTotalAssertions(totalAssertions);
        savedRun.setPassedAssertions(passedAssertions);
        savedRun.setFailedAssertions(failedAssertions);
        savedRun.setTotalDurationMs(duration);
        savedRun.setStatus(failedAssertions > 0 ? "FAILED" : "PASSED");
        savedRun.setAssertionResults(runResults);

        TestRun finalRun = testRunRepository.save(savedRun);
        return mapper.toTestRunResultDto(finalRun);
    }

    public TestAssertionResult evaluateAssertion(TestRun run, TestCase tc, TestAssertion assertion, ResponseExecutionDto response) {
        TestAssertionResult result = new TestAssertionResult();
        result.setTestRun(run);
        result.setTestCaseId(tc != null ? tc.getId() : null);
        result.setTestCaseName(tc != null ? tc.getName() : "Direct Assertion Check");
        result.setAssertionType(assertion.getType());
        result.setTargetProperty(assertion.getTargetProperty());
        result.setOperator(assertion.getOperator());
        result.setExpectedValue(assertion.getExpectedValue());

        String type = assertion.getType().toUpperCase(Locale.ROOT);
        String op = assertion.getOperator().toUpperCase(Locale.ROOT);
        String expected = assertion.getExpectedValue() != null ? assertion.getExpectedValue().trim() : "";

        try {
            switch (type) {
                case "STATUS_CODE" -> {
                    int actualCode = response.getStatusCode();
                    result.setActualValue(String.valueOf(actualCode));
                    boolean passed = switch (op) {
                        case "EQUALS" -> actualCode == Integer.parseInt(expected);
                        case "NOT_EQUALS" -> actualCode != Integer.parseInt(expected);
                        case "LESS_THAN" -> actualCode < Integer.parseInt(expected);
                        case "GREATER_THAN" -> actualCode > Integer.parseInt(expected);
                        default -> false;
                    };
                    result.setPassed(passed);
                    result.setMessage(passed ? "Status code " + actualCode + " matches expectation" :
                            "Expected status code " + expected + " (" + op + ") but got " + actualCode);
                }
                case "RESPONSE_TIME" -> {
                    long actualDuration = response.getDurationMs();
                    result.setActualValue(actualDuration + "ms");
                    long threshold = Long.parseLong(expected.replaceAll("[^0-9]", ""));
                    boolean passed = switch (op) {
                        case "LESS_THAN" -> actualDuration <= threshold;
                        case "GREATER_THAN" -> actualDuration > threshold;
                        case "EQUALS" -> actualDuration == threshold;
                        default -> false;
                    };
                    result.setPassed(passed);
                    result.setMessage(passed ? "Response time " + actualDuration + "ms was within threshold" :
                            "Response time " + actualDuration + "ms exceeded expectation of " + threshold + "ms (" + op + ")");
                }
                case "HEADER_EXISTS" -> {
                    String headerName = assertion.getTargetProperty();
                    boolean exists = response.getHeaders() != null && response.getHeaders().keySet().stream()
                            .anyMatch(h -> h.equalsIgnoreCase(headerName));
                    result.setActualValue(exists ? "Header present" : "Header absent");
                    result.setPassed(exists);
                    result.setMessage(exists ? "Header '" + headerName + "' exists" : "Header '" + headerName + "' was not found");
                }
                case "HEADER_EQUALS" -> {
                    String headerName = assertion.getTargetProperty();
                    String actualHeader = response.getHeaders() != null ?
                            response.getHeaders().entrySet().stream()
                                    .filter(e -> e.getKey().equalsIgnoreCase(headerName))
                                    .map(Map.Entry::getValue)
                                    .findFirst().orElse(null) : null;
                    result.setActualValue(actualHeader != null ? actualHeader : "<null>");
                    boolean passed;
                    if (actualHeader == null) {
                        passed = false;
                    } else if (op.equals("CONTAINS")) {
                        passed = actualHeader.toLowerCase().contains(expected.toLowerCase());
                    } else {
                        passed = actualHeader.equalsIgnoreCase(expected);
                    }
                    result.setPassed(passed);
                    result.setMessage(passed ? "Header matched: " + actualHeader : "Expected header '" + headerName + "' to match '" + expected + "' but got '" + actualHeader + "'");
                }
                case "JSON_EXISTS" -> {
                    String path = assertion.getTargetProperty();
                    Object val = extractJsonPath(response.getBody(), path);
                    boolean exists = val != null;
                    result.setActualValue(exists ? "Path exists (" + val + ")" : "Path not found");
                    result.setPassed(exists);
                    result.setMessage(exists ? "JSONPath '" + path + "' resolved successfully" : "JSONPath '" + path + "' did not match any element in response");
                }
                case "JSON_EQUALS" -> {
                    String path = assertion.getTargetProperty();
                    Object val = extractJsonPath(response.getBody(), path);
                    String actualStr = val != null ? String.valueOf(val) : "<null>";
                    result.setActualValue(actualStr);
                    boolean passed;
                    if (val == null) {
                        passed = false;
                    } else if (op.equals("CONTAINS")) {
                        passed = actualStr.contains(expected);
                    } else if (op.equals("NOT_EQUALS")) {
                        passed = !actualStr.equals(expected);
                    } else {
                        passed = actualStr.equals(expected);
                    }
                    result.setPassed(passed);
                    result.setMessage(passed ? "JSON value matched expected '" + expected + "'" :
                            "Expected JSONPath '" + path + "' to be '" + expected + "' but was '" + actualStr + "'");
                }
                default -> {
                    result.setPassed(false);
                    result.setActualValue("UNKNOWN_ASSERTION_TYPE");
                    result.setMessage("Unsupported assertion type: " + type);
                }
            }
        } catch (Exception e) {
            result.setPassed(false);
            result.setActualValue("EVALUATION_ERROR: " + e.getMessage());
            result.setMessage("Failed to evaluate assertion: " + e.getMessage());
        }

        return result;
    }

    private Object extractJsonPath(String body, String path) {
        if (body == null || body.trim().isEmpty() || path == null || path.trim().isEmpty()) {
            return null;
        }
        try {
            return JsonPath.read(body, path);
        } catch (Exception e) {
            return null;
        }
    }

    public Page<TestRunResultDto> getTestRuns(int page, int size) {
        return testRunRepository.findAllByOrderByCreatedAtDesc(PageRequest.of(page, size, Sort.by("createdAt").descending()))
                .map(mapper::toTestRunResultDto);
    }

    public TestRunResultDto getTestRunById(Long id) {
        TestRun run = testRunRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestRun", id));
        return mapper.toTestRunResultDto(run);
    }

    public GenerateTestsResponseDto generateTestSuggestions(GenerateTestsRequestDto req) {
        List<TestAssertionDto> suggestions = new ArrayList<>();

        // 1. Status Code assertion
        suggestions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", String.valueOf(req.getStatusCode())));

        // 2. Response Time assertion (generous threshold based on actual)
        long duration = req.getDurationMs() > 0 ? req.getDurationMs() : 150;
        long timeThreshold = Math.max(1000L, duration * 3);
        suggestions.add(new TestAssertionDto("RESPONSE_TIME", "", "LESS_THAN", timeThreshold + "ms"));

        // 3. Content-Type assertion if JSON
        if (req.getResponseHeaders() != null) {
            String contentType = req.getResponseHeaders().get("content-type");
            if (contentType != null && contentType.contains("application/json")) {
                suggestions.add(new TestAssertionDto("HEADER_EQUALS", "content-type", "CONTAINS", "application/json"));
            }
        }

        // 4. Sample JSON field assertions if valid JSON
        if (req.getResponseBody() != null && req.getResponseBody().trim().startsWith("{")) {
            try {
                Map<String, Object> map = JsonPath.read(req.getResponseBody(), "$");
                for (Map.Entry<String, Object> entry : map.entrySet()) {
                    if (suggestions.size() >= 6) break;
                    String key = entry.getKey();
                    Object val = entry.getValue();
                    if (val instanceof String || val instanceof Number || val instanceof Boolean) {
                        suggestions.add(new TestAssertionDto("JSON_EQUALS", "$." + key, "EQUALS", String.valueOf(val)));
                    } else if (val instanceof List || val instanceof Map) {
                        suggestions.add(new TestAssertionDto("JSON_EXISTS", "$." + key, "EXISTS", ""));
                    }
                }
            } catch (Exception ignored) {}
        }

        String name = (req.getName() != null && !req.getName().isEmpty())
                ? "Test Suite for " + req.getName()
                : "Automated Suite for " + req.getMethod() + " " + req.getUrl();

        return new GenerateTestsResponseDto(name, suggestions,
                "Derived " + suggestions.size() + " assertions automatically based on actual response status, headers, and payload schema.");
    }
}
