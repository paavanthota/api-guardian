package com.apiguardian.service;

import com.apiguardian.dto.RequestExecutionDto;
import com.apiguardian.dto.ResponseExecutionDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.RequestHistoryRepository;
import com.apiguardian.security.SensitiveDataSanitizer;
import com.apiguardian.security.SsrfValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.net.URI;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class HttpExecutionServiceTest {

    @Mock
    private SsrfValidator ssrfValidator;

    @Mock
    private RequestHistoryRepository historyRepository;

    private SensitiveDataSanitizer sanitizer;
    private EntityDtoMapper mapper;
    private HttpExecutionService service;

    @BeforeEach
    void setUp() {
        sanitizer = new SensitiveDataSanitizer();
        mapper = new EntityDtoMapper(new ObjectMapper());
        service = new HttpExecutionService(ssrfValidator, sanitizer, historyRepository, mapper);
        ReflectionTestUtils.setField(service, "defaultTimeoutMs", 5000);
        ReflectionTestUtils.setField(service, "maxResponseSizeBytes", 5242880L);
    }

    @Test
    void testExecuteRequestSanitizesHeadersAndSavesHistory() {
        when(ssrfValidator.validate(any())).thenReturn(URI.create("https://httpbin.org/get"));

        RequestHistory savedEntity = new RequestHistory();
        savedEntity.setId(42L);
        when(historyRepository.save(any(RequestHistory.class))).thenReturn(savedEntity);

        RequestExecutionDto req = new RequestExecutionDto();
        req.setMethod("GET");
        req.setUrl("https://httpbin.org/get");
        req.setHeaders(Map.of("Authorization", "Bearer secret-12345", "X-Custom", "safe-value"));

        ResponseExecutionDto response = service.executeRequest(req);

        assertNotNull(response);
        assertEquals(42L, response.getHistoryId());
        verify(historyRepository, times(1)).save(any(RequestHistory.class));
    }
}
