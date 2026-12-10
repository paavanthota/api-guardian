package com.apiguardian.service;

import com.apiguardian.dto.*;
import com.apiguardian.entity.*;
import com.apiguardian.exception.ResourceNotFoundException;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.*;
import com.jayway.jsonpath.InvalidPathException;
import com.jayway.jsonpath.JsonPath;
import com.jayway.jsonpath.PathNotFoundException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.regex.Pattern;

@Service
public class TestEngineService {

    private static final Logger log = LoggerFactory.getLogger(TestEngineService.class);
    private static final Set<String> VOLATILE_KEY_NAMES = Set.of(
            "servertime", "timestamp", "createdat", "updatedat", "datetime",
            "date", "time", "traceid", "requestid", "correlationid", "uuid", "nonce"
    );
    private static final Pattern ISO_TIMESTAMP_PATTERN = Pattern.compile(
            "^\\d{4}-\\d{2}-\\d{2}[T ]\\d{2}:\\d{2}:\\d{2}(\\.\\d+)?(Z|[+-]\\d{2}:?\\d{2})?$"
    );

    private final TestSuiteRepository suiteRepository;
    private final TestCaseRepository caseRepository;
    private final TestAssertionRepository assertionRepository;
    private final TestRunRepository testRunRepository;
    private final TestAssertionResultRepository assertionResultRepository;
    private final ApiCollectionRepository collectionRepository;
    private final HttpExecutionService httpExecutionService;
    private final EntityDtoMapper mapper;

    public TestEngineService(TestSuiteRepository suiteRepository,
                             TestCaseRepository caseRepository,
                             TestAssertionRepository assertionRepository,
                             TestRunRepository testRunRepository,
                             TestAssertionResultRepository assertionResultRepository,
                             ApiCollectionRepository collectionRepository,
                             HttpExecutionService httpExecutionService,
                             EntityDtoMapper mapper) {
        this.suiteRepository = suiteRepository;
        this.caseRepository = caseRepository;
        this.assertionRepository = assertionRepository;
        this.testRunRepository = testRunRepository;
        this.assertionResultRepository = assertionResultRepository;
        this.collectionRepository = collectionRepository;
        this.httpExecutionService = httpExecutionService;
        this.mapper = mapper;
    }

    @Transactional(readOnly = true)
    public List<TestSuiteDto> getAllSuites() {
        return suiteRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(mapper::toTestSuiteDto)
                .toList();
    }

    @Transactional(readOnly = true)
    public TestSuiteDto getSuiteById(Long id) {
        TestSuite suite = suiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", id));
        return mapper.toTestSuiteDto(suite);
    }

    @Transactional
    public TestSuiteDto createSuite(TestSuiteDto dto) {
        TestSuite suite = new TestSuite();
        suite.setName(dto.getName().trim());
        suite.setDescription(dto.getDescription());
        if (dto.getCollectionId() != null) {
            ApiCollection collection = collectionRepository.findById(dto.getCollectionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Collection", dto.getCollectionId()));
            suite.setCollection(collection);
        }
        TestSuite saved = suiteRepository.save(suite);

        if (dto.getTestCases() != null) {
            for (int i = 0; i < dto.getTestCases().size(); i++) {
                TestCaseDto cDto = dto.getTestCases().get(i);
                createTestCaseInternal(saved, cDto, i);
            }
        }
        return getSuiteById(saved.getId());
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
        TestSuite suite = suiteRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", id));
        List<TestRun> runs = testRunRepository.findByTestSuiteIdOrderByCreatedAtDesc(id);
        if (!runs.isEmpty()) {
            for (TestRun run : runs) {
                run.setTestSuite(null);
            }
            testRunRepository.saveAll(runs);
            testRunRepository.flush();
        }
        suiteRepository.delete(suite);
    }

    @Transactional
    public void deleteTestCase(Long id) {
        if (!caseRepository.existsById(id)) {
            throw new ResourceNotFoundException("TestCase", id);
        }
        caseRepository.deleteById(id);
    }

    public TestRunResultDto runTestSuite(Long suiteId) {
        TestSuite suite = suiteRepository.findById(suiteId)
                .orElseThrow(() -> new ResourceNotFoundException("TestSuite", suiteId));

        List<TestCase> testCases = caseRepository.findByTestSuiteIdOrderByExecutionOrderAsc(suiteId);
        if (testCases.isEmpty()) {
            throw new IllegalArgumentException("Test suite '" + suite.getName() + "' has no test cases. Add at least one test case before running.");
        }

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

            List<TestAssertion> assertions = assertionRepository.findByTestCaseId(tc.getId());

            ResponseExecutionDto resp;
            try {
                resp = httpExecutionService.executeRequest(req);
            } catch (Exception ex) {
                failedTests++;
                int count = Math.max(1, assertions.size());
                totalAssertions += count;
                failedAssertions += count;
                if (assertions.isEmpty()) {
                    TestAssertionResult errResult = new TestAssertionResult();
                    errResult.setTestRun(savedRun);
                    errResult.setTestCaseId(tc.getId());
                    errResult.setTestCaseName(tc.getName());
                    errResult.setAssertionType("REQUEST_EXECUTION");
                    errResult.setOperator("EQUALS");
                    errResult.setExpectedValue("Valid response");
                    errResult.setActualValue(truncate(ex.getMessage(), 1000));
                    errResult.setPassed(false);
                    errResult.setMessage("Request execution blocked or failed: " + ex.getMessage());
                    runResults.add(errResult);
                } else {
                    for (TestAssertion assertion : assertions) {
                        TestAssertionResult errResult = new TestAssertionResult();
                        errResult.setTestRun(savedRun);
                        errResult.setTestCaseId(tc.getId());
                        errResult.setTestCaseName(tc.getName());
                        errResult.setAssertionType(assertion.getType());
                        errResult.setTargetProperty(assertion.getTargetProperty());
                        errResult.setOperator(assertion.getOperator());
                        errResult.setExpectedValue(assertion.getExpectedValue());
                        errResult.setActualValue(truncate("EXECUTION_BLOCKED: " + ex.getMessage(), 1000));
                        errResult.setPassed(false);
                        errResult.setMessage("Request execution blocked or failed: " + ex.getMessage());
                        runResults.add(errResult);
                    }
                }
                continue;
            }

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
        savedRun.setStatus(failedTests > 0 || failedAssertions > 0 ? "FAILED" : "PASSED");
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
        result.setExpectedValue(truncate(assertion.getExpectedValue(), 1000));

        String type = assertion.getType().toUpperCase(Locale.ROOT);
        String op = assertion.getOperator().toUpperCase(Locale.ROOT);
        String expected = assertion.getExpectedValue() != null ? assertion.getExpectedValue().trim() : "";

        try {
            switch (type) {
                case "STATUS_CODE" -> {
                    int actualCode = response.getStatusCode();
                    result.setActualValue(String.valueOf(actualCode));
                    int expectedCode = Integer.parseInt(expected);
                    boolean passed = switch (op) {
                        case "EQUALS" -> actualCode == expectedCode;
                        case "NOT_EQUALS" -> actualCode != expectedCode;
                        case "LESS_THAN" -> actualCode < expectedCode;
                        case "GREATER_THAN" -> actualCode > expectedCode;
                        default -> throw new IllegalArgumentException("Unsupported operator '" + op + "' for STATUS_CODE");
                    };
                    result.setPassed(passed);
                    result.setMessage(passed ? "Status code " + actualCode + " matches expectation" :
                            "Expected status code " + expected + " (" + op + ") but got " + actualCode);
                }
                case "RESPONSE_TIME" -> {
                    long actualDuration = response.getDurationMs();
                    result.setActualValue(actualDuration + "ms");
                    String numericPart = expected.toLowerCase(Locale.ROOT).replace("ms", "").trim();
                    long threshold = Long.parseLong(numericPart);
                    if (threshold < 0) {
                        throw new IllegalArgumentException("Response time threshold must be >= 0");
                    }
                    boolean passed = switch (op) {
                        case "LESS_THAN" -> actualDuration < threshold;
                        case "GREATER_THAN" -> actualDuration > threshold;
                        case "EQUALS" -> actualDuration == threshold;
                        default -> throw new IllegalArgumentException("Unsupported operator '" + op + "' for RESPONSE_TIME");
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
                    result.setActualValue(truncate(actualHeader != null ? actualHeader : "<null>", 1000));
                    boolean passed;
                    if (actualHeader == null) {
                        passed = op.equals("NOT_EQUALS");
                    } else if (op.equals("CONTAINS")) {
                        passed = actualHeader.toLowerCase(Locale.ROOT).contains(expected.toLowerCase(Locale.ROOT));
                    } else if (op.equals("NOT_EQUALS")) {
                        passed = !actualHeader.equalsIgnoreCase(expected);
                    } else {
                        passed = actualHeader.equalsIgnoreCase(expected);
                    }
                    result.setPassed(passed);
                    result.setMessage(passed ? "Header matched (" + op + "): " + actualHeader :
                            "Expected header '" + headerName + "' (" + op + ") '" + expected + "' but got '" + actualHeader + "'");
                }
                case "JSON_EXISTS" -> {
                    String path = assertion.getTargetProperty();
                    JsonPathResult jpResult = evaluateJsonPath(response.getBody(), path);
                    result.setActualValue(truncate(jpResult.exists()
                            ? "Path exists (" + jpResult.value() + ")"
                            : jpResult.reason(), 1000));
                    result.setPassed(jpResult.exists());
                    result.setMessage(jpResult.exists()
                            ? "JSONPath '" + path + "' resolved successfully"
                            : "JSONPath '" + path + "' failed: " + jpResult.reason());
                }
                case "JSON_EQUALS" -> {
                    String path = assertion.getTargetProperty();
                    JsonPathResult jpResult = evaluateJsonPath(response.getBody(), path);
                    String actualStr = jpResult.exists() ? String.valueOf(jpResult.value()) : "<" + jpResult.reason() + ">";
                    result.setActualValue(truncate(actualStr, 1000));
                    boolean passed;
                    if (!jpResult.exists()) {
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
                            "Expected JSONPath '" + path + "' (" + op + ") '" + expected + "' but was '" + truncate(actualStr, 200) + "'");
                }
                default -> {
                    result.setPassed(false);
                    result.setActualValue("UNKNOWN_ASSERTION_TYPE");
                    result.setMessage("Unsupported assertion type: " + type);
                }
            }
        } catch (Exception e) {
            result.setPassed(false);
            result.setActualValue(truncate("EVALUATION_ERROR: " + e.getMessage(), 1000));
            result.setMessage("Failed to evaluate assertion: " + e.getMessage());
        }

        return result;
    }

    private record JsonPathResult(boolean exists, Object value, String reason) {}

    private JsonPathResult evaluateJsonPath(String body, String path) {
        if (body == null || body.trim().isEmpty()) {
            return new JsonPathResult(false, null, "Response body is empty");
        }
        if (path == null || path.trim().isEmpty()) {
            return new JsonPathResult(false, null, "JSONPath expression is empty");
        }
        try {
            Object val = JsonPath.read(body, path);
            return new JsonPathResult(true, val, "ok");
        } catch (PathNotFoundException e) {
            return new JsonPathResult(false, null, "Path not found");
        } catch (InvalidPathException e) {
            return new JsonPathResult(false, null, "Invalid JSONPath syntax");
        } catch (Exception e) {
            return new JsonPathResult(false, null, "Response body is not valid JSON");
        }
    }

    private String truncate(String val, int maxLen) {
        if (val == null || val.length() <= maxLen) return val;
        return val.substring(0, maxLen - 3) + "...";
    }

    @Transactional(readOnly = true)
    public PagedResponseDto<TestRunResultDto> getTestRuns(int page, int size) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Page<TestRunResultDto> mapped = testRunRepository
                .findAllByOrderByCreatedAtDesc(PageRequest.of(safePage, safeSize, Sort.by("createdAt").descending()))
                .map(mapper::toTestRunResultDto);
        return mapper.toPagedResponse(mapped);
    }

    @Transactional(readOnly = true)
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

        // 3. Case-insensitive Content-Type assertion if JSON
        if (req.getResponseHeaders() != null) {
            req.getResponseHeaders().entrySet().stream()
                    .filter(e -> e.getKey() != null && e.getKey().equalsIgnoreCase("content-type"))
                    .map(Map.Entry::getValue)
                    .filter(v -> v != null && v.toLowerCase(Locale.ROOT).contains("application/json"))
                    .findFirst()
                    .ifPresent(v -> suggestions.add(new TestAssertionDto("HEADER_EQUALS", "Content-Type", "CONTAINS", "application/json")));
        }

        // 4. Sample JSON field assertions if valid JSON (object or array), avoiding brittle equality on timestamps/IDs
        String bodyTrimmed = req.getResponseBody() != null ? req.getResponseBody().trim() : "";
        if (bodyTrimmed.startsWith("{")) {
            try {
                Map<String, Object> map = JsonPath.read(bodyTrimmed, "$");
                for (Map.Entry<String, Object> entry : map.entrySet()) {
                    if (suggestions.size() >= 6) break;
                    String key = entry.getKey();
                    Object val = entry.getValue();
                    if (isVolatileField(key, val)) {
                        suggestions.add(new TestAssertionDto("JSON_EXISTS", "$." + key, "EXISTS", ""));
                    } else if (val instanceof String || val instanceof Number || val instanceof Boolean) {
                        suggestions.add(new TestAssertionDto("JSON_EQUALS", "$." + key, "EQUALS", String.valueOf(val)));
                    } else if (val instanceof List || val instanceof Map) {
                        suggestions.add(new TestAssertionDto("JSON_EXISTS", "$." + key, "EXISTS", ""));
                    }
                }
            } catch (Exception ignored) {}
        } else if (bodyTrimmed.startsWith("[")) {
            try {
                List<Object> list = JsonPath.read(bodyTrimmed, "$");
                suggestions.add(new TestAssertionDto("JSON_EXISTS", "$", "EXISTS", ""));
                if (!list.isEmpty() && suggestions.size() < 6) {
                    suggestions.add(new TestAssertionDto("JSON_EXISTS", "$[0]", "EXISTS", ""));
                }
            } catch (Exception ignored) {}
        }

        String name = (req.getName() != null && !req.getName().isEmpty())
                ? "Test Suite for " + req.getName()
                : "Automated Suite for " + req.getMethod() + " " + req.getUrl();

        return new GenerateTestsResponseDto(name, suggestions,
                "Derived " + suggestions.size() + " assertions automatically (volatile timestamps checked via JSON_EXISTS).");
    }

    private boolean isVolatileField(String key, Object val) {
        if (key != null) {
            String normalized = key.replaceAll("[_\\-]", "").toLowerCase(Locale.ROOT);
            if (VOLATILE_KEY_NAMES.contains(normalized) || normalized.endsWith("time") || normalized.endsWith("timestamp")) {
                return true;
            }
        }
        return val instanceof String str && ISO_TIMESTAMP_PATTERN.matcher(str.trim()).matches();
    }
}
