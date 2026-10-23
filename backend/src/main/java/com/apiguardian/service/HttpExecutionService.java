package com.apiguardian.service;

import com.apiguardian.dto.RequestExecutionDto;
import com.apiguardian.dto.ResponseExecutionDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.RequestHistoryRepository;
import com.apiguardian.security.SensitiveDataSanitizer;
import com.apiguardian.security.SsrfValidator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;

@Service
public class HttpExecutionService {

    private static final Logger log = LoggerFactory.getLogger(HttpExecutionService.class);

    private final SsrfValidator ssrfValidator;
    private final SensitiveDataSanitizer sanitizer;
    private final RequestHistoryRepository historyRepository;
    private final EntityDtoMapper mapper;

    @Value("${app.security.request.default-timeout-ms:10000}")
    private int defaultTimeoutMs;

    @Value("${app.security.request.max-response-size-bytes:5242880}")
    private long maxResponseSizeBytes;

    private final HttpClient httpClient;

    public HttpExecutionService(SsrfValidator ssrfValidator,
                                SensitiveDataSanitizer sanitizer,
                                RequestHistoryRepository historyRepository,
                                EntityDtoMapper mapper) {
        this.ssrfValidator = ssrfValidator;
        this.sanitizer = sanitizer;
        this.historyRepository = historyRepository;
        this.mapper = mapper;

        this.httpClient = HttpClient.newBuilder()
                .followRedirects(HttpClient.Redirect.NEVER)
                .connectTimeout(Duration.ofSeconds(5))
                .build();
    }

    @Transactional
    public ResponseExecutionDto executeRequest(RequestExecutionDto requestDto) {
        long startTime = System.currentTimeMillis();
        String method = requestDto.getMethod().toUpperCase(Locale.ROOT);

        // 1. Build and validate URL with query parameters
        String targetUrl = buildUrlWithParams(requestDto.getUrl(), requestDto.getQueryParams());
        URI validatedUri = ssrfValidator.validate(targetUrl);

        // 2. Determine Timeout
        int timeoutMs = (requestDto.getTimeoutMs() != null && requestDto.getTimeoutMs() > 0)
                ? requestDto.getTimeoutMs()
                : defaultTimeoutMs;

        // 3. Build HttpRequest
        HttpRequest.Builder reqBuilder = HttpRequest.newBuilder()
                .uri(validatedUri)
                .timeout(Duration.ofMillis(timeoutMs));

        // Add custom headers
        if (requestDto.getHeaders() != null) {
            for (Map.Entry<String, String> entry : requestDto.getHeaders().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && !entry.getKey().trim().isEmpty()) {
                    String key = entry.getKey().trim();
                    // Avoid setting restricted headers handled by Java HttpClient
                    if (!key.equalsIgnoreCase("host") && !key.equalsIgnoreCase("content-length")) {
                        try {
                            reqBuilder.header(key, entry.getValue());
                        } catch (IllegalArgumentException e) {
                            log.warn("Skipping illegal header '{}': {}", key, e.getMessage());
                        }
                    }
                }
            }
        }

        // Set body based on method
        HttpRequest.BodyPublisher bodyPublisher;
        if (requestDto.getBody() != null && !requestDto.getBody().trim().isEmpty()) {
            bodyPublisher = HttpRequest.BodyPublishers.ofString(requestDto.getBody(), StandardCharsets.UTF_8);
        } else {
            bodyPublisher = HttpRequest.BodyPublishers.noBody();
        }

        switch (method) {
            case "POST" -> reqBuilder.POST(bodyPublisher);
            case "PUT" -> reqBuilder.PUT(bodyPublisher);
            case "PATCH" -> reqBuilder.method("PATCH", bodyPublisher);
            case "DELETE" -> {
                if (requestDto.getBody() != null && !requestDto.getBody().trim().isEmpty()) {
                    reqBuilder.method("DELETE", bodyPublisher);
                } else {
                    reqBuilder.DELETE();
                }
            }
            case "HEAD" -> reqBuilder.method("HEAD", HttpRequest.BodyPublishers.noBody());
            case "OPTIONS" -> reqBuilder.method("OPTIONS", HttpRequest.BodyPublishers.noBody());
            default -> reqBuilder.GET();
        }

        ResponseExecutionDto responseDto = new ResponseExecutionDto();
        long durationMs;

        try {
            HttpResponse<byte[]> response = httpClient.send(reqBuilder.build(), HttpResponse.BodyHandlers.ofByteArray());
            durationMs = System.currentTimeMillis() - startTime;

            byte[] bodyBytes = response.body();
            long size = bodyBytes != null ? bodyBytes.length : 0;

            String responseBodyString = "";
            if (bodyBytes != null) {
                if (size > maxResponseSizeBytes) {
                    responseBodyString = "[Response truncated: exceeds " + (maxResponseSizeBytes / 1024 / 1024) + "MB limit]";
                } else {
                    responseBodyString = new String(bodyBytes, StandardCharsets.UTF_8);
                }
            }

            Map<String, String> flatHeaders = new HashMap<>();
            response.headers().map().forEach((k, v) -> {
                if (k != null && v != null && !v.isEmpty()) {
                    flatHeaders.put(k, String.join(", ", v));
                }
            });

            responseDto.setStatusCode(response.statusCode());
            responseDto.setStatusText(resolveStatusText(response.statusCode()));
            responseDto.setHeaders(flatHeaders);
            responseDto.setBody(responseBodyString);
            responseDto.setDurationMs(durationMs);
            responseDto.setSizeBytes(size);
            responseDto.setError(response.statusCode() >= 400);
            if (response.statusCode() >= 400) {
                responseDto.setErrorMessage("HTTP " + response.statusCode() + " " + responseDto.getStatusText());
            }
        } catch (HttpTimeoutException e) {
            durationMs = System.currentTimeMillis() - startTime;
            responseDto.setStatusCode(504);
            responseDto.setStatusText("Gateway Timeout");
            responseDto.setHeaders(Collections.emptyMap());
            responseDto.setBody("");
            responseDto.setDurationMs(durationMs);
            responseDto.setSizeBytes(0);
            responseDto.setError(true);
            responseDto.setErrorMessage("Request timed out after " + timeoutMs + "ms: " + e.getMessage());
        } catch (Exception e) {
            durationMs = System.currentTimeMillis() - startTime;
            responseDto.setStatusCode(502);
            responseDto.setStatusText("Bad Gateway");
            responseDto.setHeaders(Collections.emptyMap());
            responseDto.setBody("");
            responseDto.setDurationMs(durationMs);
            responseDto.setSizeBytes(0);
            responseDto.setError(true);
            responseDto.setErrorMessage("Failed to connect to target server: " + e.getMessage());
        }

        // 4. Save to Request History with sanitized credentials
        RequestHistory history = new RequestHistory();
        history.setMethod(method);
        history.setUrl(targetUrl);
        history.setRequestHeadersJson(mapper.toJson(sanitizer.sanitizeHeaders(requestDto.getHeaders())));
        history.setRequestBody(sanitizer.sanitizeBody(requestDto.getBody()));
        history.setStatusCode(responseDto.getStatusCode());
        history.setStatusText(responseDto.getStatusText());
        history.setResponseHeadersJson(mapper.toJson(responseDto.getHeaders()));
        history.setResponseBody(responseDto.getBody());
        history.setResponseTimeMs(responseDto.getDurationMs());
        history.setResponseSizeBytes(responseDto.getSizeBytes());
        history.setError(responseDto.isError());
        history.setErrorMessage(responseDto.getErrorMessage());

        RequestHistory saved = historyRepository.save(history);
        responseDto.setHistoryId(saved.getId());

        return responseDto;
    }

    private String buildUrlWithParams(String baseUrl, Map<String, String> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return baseUrl;
        }

        StringBuilder sb = new StringBuilder(baseUrl);
        boolean first = !baseUrl.contains("?");
        if (first) {
            sb.append("?");
        } else if (!baseUrl.endsWith("&") && !baseUrl.endsWith("?")) {
            sb.append("&");
        }

        for (Map.Entry<String, String> entry : queryParams.entrySet()) {
            if (entry.getKey() != null && !entry.getKey().trim().isEmpty()) {
                if (!first) {
                    sb.append("&");
                }
                first = false;
                sb.append(URLEncoder.encode(entry.getKey().trim(), StandardCharsets.UTF_8));
                sb.append("=");
                if (entry.getValue() != null) {
                    sb.append(URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8));
                }
            }
        }
        return sb.toString();
    }

    private String resolveStatusText(int code) {
        return switch (code) {
            case 200 -> "OK";
            case 201 -> "Created";
            case 202 -> "Accepted";
            case 204 -> "No Content";
            case 301 -> "Moved Permanently";
            case 302 -> "Found";
            case 304 -> "Not Modified";
            case 400 -> "Bad Request";
            case 401 -> "Unauthorized";
            case 403 -> "Forbidden";
            case 404 -> "Not Found";
            case 405 -> "Method Not Allowed";
            case 409 -> "Conflict";
            case 422 -> "Unprocessable Entity";
            case 429 -> "Too Many Requests";
            case 500 -> "Internal Server Error";
            case 502 -> "Bad Gateway";
            case 503 -> "Service Unavailable";
            case 504 -> "Gateway Timeout";
            default -> "HTTP Status " + code;
        };
    }
}
