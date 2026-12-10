package com.apiguardian.mapper;

import com.apiguardian.dto.*;
import com.apiguardian.entity.*;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.data.domain.Page;
import org.springframework.stereotype.Component;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Component
public class EntityDtoMapper {

    private static final Logger log = LoggerFactory.getLogger(EntityDtoMapper.class);
    private final ObjectMapper objectMapper;

    public EntityDtoMapper(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public CollectionDto toCollectionDto(ApiCollection entity, long requestCount) {
        if (entity == null) return null;
        CollectionDto dto = new CollectionDto();
        dto.setId(entity.getId());
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setDemo(entity.isDemo());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        dto.setRequestCount(requestCount);
        return dto;
    }

    public SavedRequestDto toSavedRequestDto(SavedRequest entity) {
        if (entity == null) return null;
        SavedRequestDto dto = new SavedRequestDto();
        dto.setId(entity.getId());
        dto.setCollectionId(entity.getCollection() != null ? entity.getCollection().getId() : null);
        dto.setName(entity.getName());
        dto.setMethod(entity.getMethod());
        dto.setUrl(entity.getUrl());
        dto.setHeaders(parseMap(entity.getHeadersJson()));
        dto.setQueryParams(parseMap(entity.getQueryParamsJson()));
        dto.setBody(entity.getBody());
        dto.setDescription(entity.getDescription());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    public SavedRequest toSavedRequestEntity(SavedRequestDto dto, ApiCollection collection) {
        if (dto == null) return null;
        SavedRequest entity = new SavedRequest();
        entity.setId(dto.getId());
        entity.setCollection(collection);
        entity.setName(dto.getName());
        entity.setMethod(dto.getMethod());
        entity.setUrl(dto.getUrl());
        entity.setHeadersJson(toJson(dto.getHeaders()));
        entity.setQueryParamsJson(toJson(dto.getQueryParams()));
        entity.setBody(dto.getBody());
        entity.setDescription(dto.getDescription());
        return entity;
    }

    public TestSuiteDto toTestSuiteDto(TestSuite entity) {
        if (entity == null) return null;
        TestSuiteDto dto = new TestSuiteDto();
        dto.setId(entity.getId());
        dto.setCollectionId(entity.getCollection() != null ? entity.getCollection().getId() : null);
        dto.setName(entity.getName());
        dto.setDescription(entity.getDescription());
        dto.setCreatedAt(entity.getCreatedAt());
        dto.setUpdatedAt(entity.getUpdatedAt());
        if (entity.getTestCases() != null) {
            dto.setCasesCount(entity.getTestCases().size());
            dto.setTestCases(entity.getTestCases().stream().map(this::toTestCaseDto).collect(Collectors.toList()));
        } else {
            dto.setCasesCount(0);
            dto.setTestCases(Collections.emptyList());
        }
        return dto;
    }

    public TestCaseDto toTestCaseDto(TestCase entity) {
        if (entity == null) return null;
        TestCaseDto dto = new TestCaseDto();
        dto.setId(entity.getId());
        dto.setTestSuiteId(entity.getTestSuite() != null ? entity.getTestSuite().getId() : null);
        dto.setName(entity.getName());
        dto.setMethod(entity.getMethod());
        dto.setUrl(entity.getUrl());
        dto.setHeaders(parseMap(entity.getHeadersJson()));
        dto.setQueryParams(parseMap(entity.getQueryParamsJson()));
        dto.setBody(entity.getBody());
        dto.setExecutionOrder(entity.getExecutionOrder());
        if (entity.getAssertions() != null) {
            dto.setAssertions(entity.getAssertions().stream().map(this::toTestAssertionDto).collect(Collectors.toList()));
        } else {
            dto.setAssertions(Collections.emptyList());
        }
        return dto;
    }

    public TestAssertionDto toTestAssertionDto(TestAssertion entity) {
        if (entity == null) return null;
        TestAssertionDto dto = new TestAssertionDto();
        dto.setId(entity.getId());
        dto.setType(entity.getType());
        dto.setTargetProperty(entity.getTargetProperty());
        dto.setOperator(entity.getOperator());
        dto.setExpectedValue(entity.getExpectedValue());
        return dto;
    }

    public TestRunResultDto toTestRunResultDto(TestRun entity) {
        if (entity == null) return null;
        TestRunResultDto dto = new TestRunResultDto();
        dto.setId(entity.getId());
        dto.setTestSuiteId(entity.getTestSuite() != null ? entity.getTestSuite().getId() : null);
        dto.setSuiteName(entity.getSuiteName());
        dto.setTotalTests(entity.getTotalTests());
        dto.setPassedTests(entity.getPassedTests());
        dto.setFailedTests(entity.getFailedTests());
        dto.setTotalAssertions(entity.getTotalAssertions());
        dto.setPassedAssertions(entity.getPassedAssertions());
        dto.setFailedAssertions(entity.getFailedAssertions());
        dto.setTotalDurationMs(entity.getTotalDurationMs());
        dto.setStatus(entity.getStatus());
        dto.setCreatedAt(entity.getCreatedAt());
        if (entity.getAssertionResults() != null) {
            dto.setAssertionResults(entity.getAssertionResults().stream()
                    .map(this::toTestAssertionResultDto)
                    .collect(Collectors.toList()));
        }
        return dto;
    }

    public TestAssertionResultDto toTestAssertionResultDto(TestAssertionResult entity) {
        if (entity == null) return null;
        TestAssertionResultDto dto = new TestAssertionResultDto();
        dto.setId(entity.getId());
        dto.setTestCaseId(entity.getTestCaseId());
        dto.setTestCaseName(entity.getTestCaseName());
        dto.setAssertionType(entity.getAssertionType());
        dto.setTargetProperty(entity.getTargetProperty());
        dto.setOperator(entity.getOperator());
        dto.setExpectedValue(entity.getExpectedValue());
        dto.setActualValue(entity.getActualValue());
        dto.setPassed(entity.isPassed());
        dto.setMessage(entity.getMessage());
        return dto;
    }

    public RequestHistoryDto toRequestHistoryDto(RequestHistory entity) {
        if (entity == null) return null;
        RequestHistoryDto dto = new RequestHistoryDto();
        dto.setId(entity.getId());
        dto.setMethod(entity.getMethod());
        dto.setUrl(entity.getUrl());
        dto.setRequestHeadersJson(entity.getRequestHeadersJson());
        dto.setRequestBody(entity.getRequestBody());
        dto.setStatusCode(entity.getStatusCode());
        dto.setStatusText(entity.getStatusText());
        dto.setResponseHeadersJson(entity.getResponseHeadersJson());
        dto.setResponseBody(entity.getResponseBody());
        dto.setResponseTimeMs(entity.getResponseTimeMs());
        dto.setResponseSizeBytes(entity.getResponseSizeBytes());
        dto.setError(entity.isError());
        dto.setErrorMessage(entity.getErrorMessage());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    public AiAnalysisHistoryDto toAiAnalysisHistoryDto(AiAnalysisHistory entity) {
        if (entity == null) return null;
        AiAnalysisHistoryDto dto = new AiAnalysisHistoryDto();
        dto.setId(entity.getId());
        dto.setStatusCode(entity.getStatusCode());
        dto.setErrorMessage(entity.getErrorMessage());
        dto.setRequestUrl(entity.getRequestUrl());
        dto.setProviderUsed(entity.getProviderUsed());
        dto.setSummary(entity.getSummary());
        dto.setLikelyCauses(parseStringList(entity.getLikelyCausesJson()));
        dto.setSuggestedFixes(parseStringList(entity.getSuggestedFixesJson()));
        dto.setBeginnerExplanation(entity.getBeginnerExplanation());
        dto.setCorrectedRequest(parseValue(entity.getCorrectedRequestJson(), new TypeReference<RequestExecutionDto>() {}));
        dto.setSuggestedAssertions(parseValue(entity.getSuggestedAssertionsJson(), new TypeReference<List<TestAssertionDto>>() {}));
        dto.setConfidenceScore(entity.getConfidenceScore());
        dto.setCreatedAt(entity.getCreatedAt());
        return dto;
    }

    public <T> PagedResponseDto<T> toPagedResponse(Page<T> page) {
        return new PagedResponseDto<>(
                page.getContent(),
                page.getNumber(),
                page.getSize(),
                page.getTotalElements(),
                page.getTotalPages(),
                page.isFirst(),
                page.isLast()
        );
    }

    public List<String> parseStringList(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyList();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<List<String>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse JSON string list: {}", e.getMessage());
            return Collections.emptyList();
        }
    }

    public <T> T parseValue(String json, TypeReference<T> typeRef) {
        if (json == null || json.trim().isEmpty()) {
            return null;
        }
        try {
            return objectMapper.readValue(json, typeRef);
        } catch (Exception e) {
            log.warn("Failed to parse JSON value: {}", e.getMessage());
            return null;
        }
    }

    public Map<String, String> parseMap(String json) {
        if (json == null || json.trim().isEmpty()) {
            return Collections.emptyMap();
        }
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, String>>() {});
        } catch (Exception e) {
            log.warn("Failed to parse JSON map: {}", e.getMessage());
            return Collections.emptyMap();
        }
    }

    public String toJson(Object obj) {
        if (obj == null) return null;
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            log.warn("Failed to serialize object to JSON: {}", e.getMessage());
            return null;
        }
    }
}
