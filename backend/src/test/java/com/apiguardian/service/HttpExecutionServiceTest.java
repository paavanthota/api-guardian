package com.apiguardian.service;

import com.apiguardian.dto.RequestExecutionDto;
import com.apiguardian.dto.ResponseExecutionDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.RequestHistoryRepository;
import com.apiguardian.security.SensitiveDataSanitizer;
import com.apiguardian.security.SsrfValidator;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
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
    private HttpServer mockServer;
    private int serverPort;

    @BeforeEach
    void setUp() throws Exception {
        sanitizer = new SensitiveDataSanitizer();
        mapper = new EntityDtoMapper(new ObjectMapper());
        service = new HttpExecutionService(ssrfValidator, sanitizer, historyRepository, mapper);
        ReflectionTestUtils.setField(service, "defaultTimeoutMs", 5000);
        ReflectionTestUtils.setField(service, "maxResponseSizeBytes", 1024L);

        mockServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        serverPort = mockServer.getAddress().getPort();
        mockServer.createContext("/echo", exchange -> {
            byte[] resp = "{\"ok\":true,\"token\":\"secret-response-token\"}".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "application/json");
            exchange.getResponseHeaders().add("Set-Cookie", "session=abc123; HttpOnly");
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        mockServer.createContext("/huge", exchange -> {
            byte[] resp = "A".repeat(2048).getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, resp.length);
            try (OutputStream os = exchange.getResponseBody()) {
                os.write(resp);
            }
        });
        mockServer.start();
    }

    @AfterEach
    void tearDown() {
        if (mockServer != null) {
            mockServer.stop(0);
        }
    }

    @Test
    void testExecuteRequestSanitizesHeadersUrlAndBodyAndSavesHistory() throws Exception {
        String target = "http://127.0.0.1:" + serverPort + "/echo?api_key=my-secret-key";
        when(ssrfValidator.validateAndResolve(any())).thenReturn(
                new SsrfValidator.ResolvedTarget(URI.create(target), new InetAddress[]{InetAddress.getByName("127.0.0.1")})
        );

        RequestHistory savedEntity = new RequestHistory();
        savedEntity.setId(42L);
        when(historyRepository.save(any(RequestHistory.class))).thenReturn(savedEntity);

        RequestExecutionDto req = new RequestExecutionDto();
        req.setMethod("POST");
        req.setUrl("http://127.0.0.1:" + serverPort + "/echo");
        req.setQueryParams(Map.of("api_key", "my-secret-key"));
        req.setHeaders(Map.of("Authorization", "Bearer secret-12345", "X-Custom", "safe-value"));
        req.setBody("{\"password\":\"hunter2\",\"user\":\"alice\"}");

        ResponseExecutionDto response = service.executeRequest(req);

        assertNotNull(response);
        assertEquals(200, response.getStatusCode());
        assertEquals(42L, response.getHistoryId());

        ArgumentCaptor<RequestHistory> captor = ArgumentCaptor.forClass(RequestHistory.class);
        verify(historyRepository, times(1)).save(captor.capture());
        RequestHistory persisted = captor.getValue();
        assertTrue(persisted.getUrl().contains("api_key=[REDACTED]"));
        assertTrue(persisted.getRequestHeadersJson().contains("[REDACTED]"));
        assertFalse(persisted.getRequestHeadersJson().contains("secret-12345"));
        assertFalse(persisted.getRequestBody().contains("hunter2"));
        assertFalse(persisted.getResponseHeadersJson().contains("abc123"));
        assertFalse(persisted.getResponseBody().contains("secret-response-token"));
    }

    @Test
    void testExecuteRequestTruncatesOversizedResponse() throws Exception {
        String target = "http://127.0.0.1:" + serverPort + "/huge";
        when(ssrfValidator.validateAndResolve(any())).thenReturn(
                new SsrfValidator.ResolvedTarget(URI.create(target), new InetAddress[]{InetAddress.getByName("127.0.0.1")})
        );
        RequestHistory savedEntity = new RequestHistory();
        savedEntity.setId(43L);
        when(historyRepository.save(any(RequestHistory.class))).thenReturn(savedEntity);

        RequestExecutionDto req = new RequestExecutionDto();
        req.setMethod("GET");
        req.setUrl(target);

        ResponseExecutionDto response = service.executeRequest(req);
        assertEquals(200, response.getStatusCode());
        assertTrue(response.getBody().contains("[Response truncated"));
    }

    @Test
    void testBuildUrlWithParamsDoesNotDuplicateAmpersand() {
        String result = service.buildUrlWithParams(
                "https://api.example.com/users?foo=bar#section",
                Map.of("x", "1")
        );
        assertEquals("https://api.example.com/users?foo=bar&x=1#section", result);
        assertFalse(result.contains("&&"));

        String trailingAmp = service.buildUrlWithParams(
                "https://api.example.com/users?foo=bar&",
                Map.of("x", "1")
        );
        assertEquals("https://api.example.com/users?foo=bar&x=1", trailingAmp);

        String emptyParams = service.buildUrlWithParams(
                "https://api.example.com/users",
                Map.of("  ", "ignored")
        );
        assertEquals("https://api.example.com/users", emptyParams);
    }
}
