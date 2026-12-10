package com.apiguardian.service;

import com.apiguardian.dto.RequestExecutionDto;
import com.apiguardian.dto.ResponseExecutionDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.exception.SsrfSecurityException;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.RequestHistoryRepository;
import com.apiguardian.security.SensitiveDataSanitizer;
import com.apiguardian.security.SsrfValidator;
import jakarta.annotation.PreDestroy;
import org.apache.hc.client5.http.DnsResolver;
import org.apache.hc.client5.http.classic.methods.HttpUriRequestBase;
import org.apache.hc.client5.http.config.ConnectionConfig;
import org.apache.hc.client5.http.config.RequestConfig;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManager;
import org.apache.hc.client5.http.impl.io.PoolingHttpClientConnectionManagerBuilder;
import org.apache.hc.core5.http.ContentType;
import org.apache.hc.core5.http.Header;
import org.apache.hc.core5.http.io.entity.StringEntity;
import org.apache.hc.core5.util.Timeout;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.SocketTimeoutException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.*;

@Service
public class HttpExecutionService {

    private static final Logger log = LoggerFactory.getLogger(HttpExecutionService.class);
    private static final int MIN_TIMEOUT_MS = 500;
    private static final int MAX_TIMEOUT_MS = 30000;
    private static final Set<String> RESTRICTED_HEADERS = Set.of("host", "content-length", "transfer-encoding", "connection");

    private final SsrfValidator ssrfValidator;
    private final SensitiveDataSanitizer sanitizer;
    private final RequestHistoryRepository historyRepository;
    private final EntityDtoMapper mapper;
    private final ThreadLocal<SsrfValidator.ResolvedTarget> pinnedResolution = new ThreadLocal<>();

    @Value("${app.security.request.default-timeout-ms:10000}")
    private int defaultTimeoutMs;

    @Value("${app.security.request.max-response-size-bytes:5242880}")
    private long maxResponseSizeBytes;

    private final PoolingHttpClientConnectionManager connectionManager;
    private final CloseableHttpClient httpClient;

    public HttpExecutionService(SsrfValidator ssrfValidator,
                                SensitiveDataSanitizer sanitizer,
                                RequestHistoryRepository historyRepository,
                                EntityDtoMapper mapper) {
        this.ssrfValidator = ssrfValidator;
        this.sanitizer = sanitizer;
        this.historyRepository = historyRepository;
        this.mapper = mapper;

        DnsResolver pinnedDnsResolver = new DnsResolver() {
            @Override
            public InetAddress[] resolve(String host) throws UnknownHostException {
                SsrfValidator.ResolvedTarget current = pinnedResolution.get();
                if (current != null && current.uri() != null && current.uri().getHost() != null
                        && current.uri().getHost().equalsIgnoreCase(stripBrackets(host))
                        && current.addresses() != null && current.addresses().length > 0) {
                    return current.addresses();
                }
                return HttpExecutionService.this.ssrfValidator.resolveAndValidateAddresses(
                        host, HttpExecutionService.this.ssrfValidator.isAllowLoopback());
            }

            @Override
            public String resolveCanonicalHostname(String host) throws UnknownHostException {
                InetAddress[] resolved = resolve(host);
                return resolved.length > 0 ? resolved[0].getCanonicalHostName() : host;
            }
        };

        this.connectionManager = PoolingHttpClientConnectionManagerBuilder.create()
                .setDnsResolver(pinnedDnsResolver)
                .setDefaultConnectionConfig(ConnectionConfig.custom()
                        .setConnectTimeout(Timeout.ofSeconds(5))
                        .build())
                .setMaxConnTotal(100)
                .setMaxConnPerRoute(20)
                .build();

        this.httpClient = HttpClients.custom()
                .setConnectionManager(this.connectionManager)
                .disableRedirectHandling()
                .disableCookieManagement()
                .build();
    }

    @PreDestroy
    public void shutdown() {
        try {
            httpClient.close();
        } catch (IOException ignored) {
        }
        connectionManager.close();
    }

    public ResponseExecutionDto executeRequest(RequestExecutionDto requestDto) {
        long startTime = System.currentTimeMillis();
        String method = requestDto.getMethod().toUpperCase(Locale.ROOT);

        // 1. Build URL, validate SSRF rules, and pin DNS resolution for the socket connection
        String targetUrl = buildUrlWithParams(requestDto.getUrl(), requestDto.getQueryParams());
        SsrfValidator.ResolvedTarget resolvedTarget = ssrfValidator.validateAndResolve(targetUrl);
        URI validatedUri = resolvedTarget.uri();

        // 2. Determine and clamp Timeout [500ms, 30000ms]
        int requestedTimeout = (requestDto.getTimeoutMs() != null && requestDto.getTimeoutMs() > 0)
                ? requestDto.getTimeoutMs()
                : defaultTimeoutMs;
        int timeoutMs = Math.min(Math.max(requestedTimeout, MIN_TIMEOUT_MS), MAX_TIMEOUT_MS);

        // 3. Build HttpUriRequestBase with redirects disabled
        RequestConfig requestConfig = RequestConfig.custom()
                .setConnectTimeout(Timeout.ofSeconds(5))
                .setConnectionRequestTimeout(Timeout.ofSeconds(5))
                .setResponseTimeout(Timeout.ofMilliseconds(timeoutMs))
                .setRedirectsEnabled(false)
                .build();

        HttpUriRequestBase httpRequest = new HttpUriRequestBase(method, validatedUri);
        httpRequest.setConfig(requestConfig);

        // Add custom headers
        if (requestDto.getHeaders() != null) {
            for (Map.Entry<String, String> entry : requestDto.getHeaders().entrySet()) {
                if (entry.getKey() != null && entry.getValue() != null && !entry.getKey().trim().isEmpty()) {
                    String key = entry.getKey().trim();
                    if (!RESTRICTED_HEADERS.contains(key.toLowerCase(Locale.ROOT))) {
                        httpRequest.addHeader(key, entry.getValue());
                    }
                }
            }
        }

        // Set body for payload-bearing methods
        if (supportsRequestBody(method) && requestDto.getBody() != null && !requestDto.getBody().trim().isEmpty()) {
            ContentType ct = resolveContentType(requestDto.getHeaders());
            httpRequest.setEntity(new StringEntity(requestDto.getBody(), ct, false));
        }

        ResponseExecutionDto responseDto = new ResponseExecutionDto();
        long durationMs;

        try {
            pinnedResolution.set(resolvedTarget);
            responseDto = httpClient.execute(httpRequest, response -> {
                long elapsed = System.currentTimeMillis() - startTime;
                ByteArrayOutputStream out = new ByteArrayOutputStream();
                long totalRead = 0;
                boolean truncated = false;

                if (response.getEntity() != null) {
                    byte[] buffer = new byte[8192];
                    try (InputStream bodyStream = response.getEntity().getContent()) {
                        if (bodyStream != null) {
                            int n;
                            while ((n = bodyStream.read(buffer)) != -1) {
                                totalRead += n;
                                if (totalRead > maxResponseSizeBytes) {
                                    truncated = true;
                                    break;
                                }
                                out.write(buffer, 0, n);
                            }
                        }
                    }
                }

                String responseBodyString = truncated
                        ? "[Response truncated: exceeds " + (maxResponseSizeBytes / 1024 / 1024) + "MB limit]"
                        : out.toString(StandardCharsets.UTF_8);

                Map<String, String> flatHeaders = new LinkedHashMap<>();
                for (Header h : response.getHeaders()) {
                    if (h.getName() != null && h.getValue() != null) {
                        flatHeaders.merge(h.getName(), h.getValue(), (existing, next) -> existing + ", " + next);
                    }
                }

                int code = response.getCode();
                ResponseExecutionDto dto = new ResponseExecutionDto();
                dto.setStatusCode(code);
                dto.setStatusText(resolveStatusText(code));
                dto.setHeaders(flatHeaders);
                dto.setBody(responseBodyString);
                dto.setDurationMs(elapsed);
                dto.setSizeBytes(totalRead);
                dto.setError(code >= 400);
                if (code >= 400) {
                    dto.setErrorMessage("HTTP " + code + " " + dto.getStatusText());
                }
                return dto;
            });
        } catch (SsrfSecurityException e) {
            throw e;
        } catch (SocketTimeoutException e) {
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
            if (e.getCause() instanceof SsrfSecurityException ssrfEx) {
                throw ssrfEx;
            }
            durationMs = System.currentTimeMillis() - startTime;
            responseDto.setStatusCode(502);
            responseDto.setStatusText("Bad Gateway");
            responseDto.setHeaders(Collections.emptyMap());
            responseDto.setBody("");
            responseDto.setDurationMs(durationMs);
            responseDto.setSizeBytes(0);
            responseDto.setError(true);
            responseDto.setErrorMessage("Failed to connect to target server: " + e.getMessage());
        } finally {
            pinnedResolution.remove();
        }

        // 4. Save to Request History with sanitized credentials (do not hold DB lock during HTTP call)
        RequestHistory history = new RequestHistory();
        history.setMethod(method);
        history.setUrl(sanitizer.sanitizeUrl(targetUrl));
        history.setRequestHeadersJson(mapper.toJson(sanitizer.sanitizeHeaders(requestDto.getHeaders())));
        history.setRequestBody(sanitizer.sanitizeBody(requestDto.getBody()));
        history.setStatusCode(responseDto.getStatusCode());
        history.setStatusText(responseDto.getStatusText());
        history.setResponseHeadersJson(mapper.toJson(sanitizer.sanitizeHeaders(responseDto.getHeaders())));
        history.setResponseBody(sanitizer.sanitizeBody(responseDto.getBody()));
        history.setResponseTimeMs(responseDto.getDurationMs());
        history.setResponseSizeBytes(responseDto.getSizeBytes());
        history.setError(responseDto.isError());
        history.setErrorMessage(responseDto.getErrorMessage());

        RequestHistory saved = historyRepository.save(history);
        responseDto.setHistoryId(saved.getId());

        return responseDto;
    }

    private boolean supportsRequestBody(String method) {
        return "POST".equals(method) || "PUT".equals(method) || "PATCH".equals(method) || "DELETE".equals(method);
    }

    private ContentType resolveContentType(Map<String, String> headers) {
        if (headers != null) {
            for (Map.Entry<String, String> entry : headers.entrySet()) {
                if (entry.getKey() != null && entry.getKey().equalsIgnoreCase("content-type") && entry.getValue() != null) {
                    try {
                        ContentType parsed = ContentType.parseLenient(entry.getValue());
                        if (parsed != null) {
                            return parsed.getCharset() != null ? parsed : parsed.withCharset(StandardCharsets.UTF_8);
                        }
                    } catch (Exception ignored) {
                    }
                }
            }
        }
        return ContentType.APPLICATION_JSON;
    }

    private String stripBrackets(String host) {
        if (host == null) return "";
        String trimmed = host.trim();
        if (trimmed.startsWith("[") && trimmed.endsWith("]")) {
            return trimmed.substring(1, trimmed.length() - 1);
        }
        return trimmed;
    }

    String buildUrlWithParams(String baseUrl, Map<String, String> queryParams) {
        if (queryParams == null || queryParams.isEmpty()) {
            return baseUrl;
        }

        List<String> encodedPairs = new ArrayList<>();
        for (Map.Entry<String, String> entry : queryParams.entrySet()) {
            if (entry.getKey() != null && !entry.getKey().trim().isEmpty()) {
                String encodedKey = URLEncoder.encode(entry.getKey().trim(), StandardCharsets.UTF_8);
                String encodedVal = entry.getValue() != null
                        ? URLEncoder.encode(entry.getValue(), StandardCharsets.UTF_8)
                        : "";
                encodedPairs.add(encodedKey + "=" + encodedVal);
            }
        }
        if (encodedPairs.isEmpty()) {
            return baseUrl;
        }

        String fragment = "";
        String urlWithoutFragment = baseUrl;
        int hashIdx = baseUrl.indexOf('#');
        if (hashIdx >= 0) {
            fragment = baseUrl.substring(hashIdx);
            urlWithoutFragment = baseUrl.substring(0, hashIdx);
        }

        String separator;
        if (!urlWithoutFragment.contains("?")) {
            separator = "?";
        } else if (urlWithoutFragment.endsWith("?") || urlWithoutFragment.endsWith("&")) {
            separator = "";
        } else {
            separator = "&";
        }

        return urlWithoutFragment + separator + String.join("&", encodedPairs) + fragment;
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
