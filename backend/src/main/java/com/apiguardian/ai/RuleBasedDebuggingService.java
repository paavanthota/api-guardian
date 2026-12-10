package com.apiguardian.ai;

import com.apiguardian.dto.AiAnalysisRequestDto;
import com.apiguardian.dto.AiAnalysisResponseDto;
import com.apiguardian.dto.RequestExecutionDto;
import com.apiguardian.dto.TestAssertionDto;
import org.springframework.stereotype.Service;

import java.util.*;

@Service("ruleBasedDebuggingService")
public class RuleBasedDebuggingService implements AiDebuggingService {

    @Override
    public boolean isFallbackActive() {
        return true;
    }

    @Override
    public String getProviderName() {
        return "FALLBACK_RULE_BASED (Deterministic Expert Engine)";
    }

    @Override
    public AiAnalysisResponseDto analyzeFailure(AiAnalysisRequestDto request) {
        int code = request.getStatusCode() != null ? request.getStatusCode() : 0;
        String errMsg = request.getErrorMessage() != null ? request.getErrorMessage() : "";
        String responseBody = request.getResponseBody() != null ? request.getResponseBody() : "";
        String url = request.getUrl() != null ? request.getUrl() : "";
        String method = request.getMethod() != null ? request.getMethod().toUpperCase() : "GET";

        AiAnalysisResponseDto response = new AiAnalysisResponseDto();
        response.setProviderUsed(getProviderName());
        response.setFallbackActive(true);
        response.setConfidenceScore(0.92);
        response.setConfidenceDisclaimer(
                "Notice: This diagnosis was produced by API Guardian's deterministic rule-based expert engine because no live AI API key was configured. All statements are analytical hypotheses based on HTTP standards and actual error patterns; suggested fixes have NOT been executed automatically."
        );

        List<String> likelyCauses = new ArrayList<>();
        List<String> suggestedFixes = new ArrayList<>();
        List<TestAssertionDto> suggestedAssertions = new ArrayList<>();
        RequestExecutionDto correctedRequest = new RequestExecutionDto();
        correctedRequest.setMethod(method);
        correctedRequest.setUrl(url);

        String summary;
        String beginnerExplanation;

        switch (code) {
            case 400 -> {
                summary = "HTTP 400 (Bad Request): The server rejected the request because the syntax, headers, or body were malformed or missing required parameters.";
                likelyCauses.add("A required field in the JSON request body is missing or spelled incorrectly.");
                likelyCauses.add("The JSON body has a syntax error (such as a missing bracket, trailing comma, or unescaped string).");
                likelyCauses.add("Missing 'Content-Type: application/json' header while sending a JSON payload.");
                likelyCauses.add("A required query parameter is absent from the URL.");

                suggestedFixes.add("Verify that 'Content-Type: application/json' is explicitly set in Request Headers.");
                suggestedFixes.add("Validate the JSON payload with a JSON linter to eliminate syntax mistakes.");
                suggestedFixes.add("Inspect API documentation for mandatory query parameters or schema requirements.");

                beginnerExplanation = "Imagine ordering a pizza at a counter, but when the cashier asks what crust you want, you leave that part blank. The cashier cannot make your pizza until you provide all necessary details. Similarly, a 400 Bad Request means the server received an incomplete or unreadable order from your client.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
                suggestedAssertions.add(new TestAssertionDto("HEADER_EQUALS", "Content-Type", "CONTAINS", "application/json"));

                Map<String, String> correctedHeaders = new HashMap<>(request.getRequestHeaders() != null ? request.getRequestHeaders() : Map.of());
                correctedHeaders.putIfAbsent("Content-Type", "application/json");
                correctedRequest.setHeaders(correctedHeaders);
                correctedRequest.setBody(request.getRequestBody() != null && !request.getRequestBody().isEmpty() ?
                        request.getRequestBody() : "{\n  \"example_key\": \"example_value\"\n}");
            }
            case 401 -> {
                summary = "HTTP 401 (Unauthorized): Authentication credentials are missing, invalid, or expired.";
                likelyCauses.add("The 'Authorization' header is missing entirely from the request.");
                likelyCauses.add("The Bearer token or API key is expired or has been revoked.");
                likelyCauses.add("The authorization token scheme is formatted incorrectly (e.g. missing the 'Bearer ' prefix).");

                suggestedFixes.add("Add an 'Authorization' header with the format: 'Bearer <your_token>'.");
                suggestedFixes.add("Refresh your authentication token using your login/token exchange endpoint.");
                suggestedFixes.add("Check if the API key requires a custom header name (e.g. 'X-API-Key' or 'api-token').");

                beginnerExplanation = "Think of HTTP 401 as showing up to an airport boarding gate without your boarding pass. The airline agent does not know who you are and will not let you through until you present a valid ticket.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
                suggestedAssertions.add(new TestAssertionDto("HEADER_EXISTS", "Authorization", "EXISTS", ""));

                Map<String, String> correctedHeaders = new HashMap<>(request.getRequestHeaders() != null ? request.getRequestHeaders() : Map.of());
                correctedHeaders.put("Authorization", "Bearer eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9.demo_token");
                correctedRequest.setHeaders(correctedHeaders);
            }
            case 403 -> {
                summary = "HTTP 403 (Forbidden): The server authenticated your identity, but you lack permission to access or mutate this resource.";
                likelyCauses.add("The authenticated user has an insufficient role or scope (e.g. USER attempting an ADMIN operation).");
                likelyCauses.add("The client IP is restricted by a firewall, IP allowlist, or VPC peering policy.");
                likelyCauses.add("A required CSRF token is missing on a state-changing POST/PUT/DELETE request.");

                suggestedFixes.add("Check user permissions in the administration portal or identity provider.");
                suggestedFixes.add("Verify that your API token has write/delete scopes for this endpoint.");
                suggestedFixes.add("Confirm that your client IP address is allowed to connect to this API environment.");

                beginnerExplanation = "You have shown your company ID badge to enter the building (you are authenticated), but you are trying to swipe into the server room which requires Level-3 security clearance (you are forbidden).";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
            }
            case 404 -> {
                summary = "HTTP 404 (Not Found): The server cannot locate the requested endpoint URL or resource identifier.";
                likelyCauses.add("Typo in the endpoint path or incorrect URL spelling.");
                likelyCauses.add("The specific resource ID (e.g. user ID or order ID) does not exist in the database.");
                likelyCauses.add("A trailing slash issue (e.g., '/api/users/' vs '/api/users').");
                likelyCauses.add("The API version changed or the endpoint was deprecated.");

                suggestedFixes.add("Double-check the path against API documentation, paying attention to plurals and casing.");
                suggestedFixes.add("Verify the resource ID exists by querying a list endpoint first.");
                suggestedFixes.add("Ensure the target host and port match the running service.");

                beginnerExplanation = "Think of dialing a phone number with an extra digit or looking for apartment number 404 in a building that only has 3 floors. The destination simply does not exist.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
                suggestedAssertions.add(new TestAssertionDto("RESPONSE_TIME", "", "LESS_THAN", "1000ms"));

                // If path had an invalid ID on mock users endpoint, preserve origin and suggest /api/v1/mock/users/1
                if (url.contains("/api/v1/mock/users/")) {
                    int idx = url.indexOf("/api/v1/mock/users/");
                    String origin = idx > 0 ? url.substring(0, idx) : "http://localhost:8081";
                    correctedRequest.setUrl(origin + "/api/v1/mock/users/1");
                }
            }
            case 405 -> {
                summary = "HTTP 405 (Method Not Allowed): The resource exists, but the HTTP verb (" + method + ") is not supported.";
                likelyCauses.add("Attempting to GET an endpoint that only accepts POST requests.");
                likelyCauses.add("Attempting to DELETE on a collection endpoint that only supports GET or POST.");

                suggestedFixes.add("Inspect the 'Allow' response header to see permitted HTTP methods.");
                suggestedFixes.add("Switch to the supported method (e.g. POST or GET).");

                beginnerExplanation = "Imagine pulling on a door that clearly says 'PUSH'. The door is there, but your action cannot be performed on it.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
                correctedRequest.setMethod(method.equals("GET") ? "POST" : "GET");
            }
            case 429 -> {
                summary = "HTTP 429 (Too Many Requests): The client has exceeded rate limits established by the API server.";
                likelyCauses.add("Too many rapid API calls sent without spacing or pagination.");
                likelyCauses.add("Exceeded tier limits for your API plan or IP address.");

                suggestedFixes.add("Check the 'Retry-After' response header to know how many seconds to wait.");
                suggestedFixes.add("Implement exponential backoff and jitter in client requests.");
                suggestedFixes.add("Upgrade API rate limits or cache responses locally.");

                beginnerExplanation = "Think of an amusement park ride with a turnstile that only allows 1 rider every 10 seconds. If 5 people try to push through at once, the turnstile locks.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
                suggestedAssertions.add(new TestAssertionDto("HEADER_EXISTS", "Retry-After", "EXISTS", ""));
            }
            case 500 -> {
                summary = "HTTP 500 (Internal Server Error): An unhandled exception or crash occurred inside the target server code.";
                likelyCauses.add("Unhandled NullPointerException, database query failure, or SQL syntax error on server.");
                likelyCauses.add("Database connection pool exhaustion or deadlock.");
                likelyCauses.add("Uncaught exception when parsing client input on backend.");

                suggestedFixes.add("Check backend application logs around timestamp of request.");
                suggestedFixes.add("Ensure database and microservice dependencies are healthy.");
                suggestedFixes.add("Verify input data format to avoid edge-case crashes on the server.");

                beginnerExplanation = "Think of ordering food at a restaurant, but the kitchen stove suddenly catches fire. It is not your fault as the customer; something broke inside the restaurant's kitchen.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
            }
            case 502, 503, 504 -> {
                summary = "HTTP " + code + " (Gateway or Service Unavailable): The reverse proxy or gateway could not communicate with the upstream service.";
                likelyCauses.add("The target backend service is stopped or restarting.");
                likelyCauses.add("The service took longer than the gateway timeout (e.g., query execution > 30s).");
                likelyCauses.add("Network connectivity loss or wrong target port.");

                suggestedFixes.add("Confirm that the target service process is running on the expected port.");
                suggestedFixes.add("Check server health metrics (CPU, RAM, open socket handles).");
                suggestedFixes.add("Increase proxy timeout thresholds if operations legitimately require high compute.");

                beginnerExplanation = "Imagine calling an office reception desk and asking to be transferred to the sales manager, but the manager's desk phone rings endlessly until the line disconnects.";

                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
                suggestedAssertions.add(new TestAssertionDto("RESPONSE_TIME", "", "LESS_THAN", "2000ms"));
            }
            default -> {
                summary = "API Diagnostic Analysis for Status Code " + code + ": " + errMsg;
                likelyCauses.add("Unexpected response code outside standard API contracts.");
                likelyCauses.add("Check response body for backend error payload.");
                suggestedFixes.add("Inspect full response headers and payload details.");
                suggestedFixes.add("Compare endpoint URL and request headers against documentation.");
                beginnerExplanation = "The server returned HTTP status " + code + ". In web development, status codes 2xx mean success, 4xx mean client issues, and 5xx mean server errors.";
                suggestedAssertions.add(new TestAssertionDto("STATUS_CODE", "", "EQUALS", "200"));
            }
        }

        response.setSummary(summary);
        response.setLikelyCauses(likelyCauses);
        response.setSuggestedFixes(suggestedFixes);
        response.setBeginnerExplanation(beginnerExplanation);
        response.setSuggestedAssertions(suggestedAssertions);
        response.setCorrectedRequest(correctedRequest);

        return response;
    }
}
