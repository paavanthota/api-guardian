package com.apiguardian.controller;

import com.apiguardian.dto.ApiResponse;
import com.apiguardian.dto.LearningTopicDto;
import com.apiguardian.exception.ResourceNotFoundException;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.util.List;

@RestController
@RequestMapping("/api/v1/learning")
public class LearningCenterController {

    private static final String BASE_PLACEHOLDER = "__BASE_URL__";
    private final String publicBaseUrl;
    private final List<LearningTopicDto> topicTemplates;

    public LearningCenterController(@Value("${app.public-base-url:}") String publicBaseUrl) {
        this.publicBaseUrl = publicBaseUrl != null ? publicBaseUrl.trim().replaceAll("/+$", "") : "";
        String base = BASE_PLACEHOLDER;

        this.topicTemplates = List.of(
                new LearningTopicDto(
                        "what-is-api",
                        "What is an API?",
                        "Core Fundamentals",
                        "An Application Programming Interface (API) is a contract of rules that allows two software programs to communicate with each other over a network.",
                        "Think of a restaurant waiter: you (the client) look at the menu and tell the waiter your order. The waiter brings your order to the kitchen (the server), and then delivers your meal back to you. The waiter is the API.",
                        "GET https://api.github.com/users/octocat\n// Returns user details for 'octocat' in JSON format",
                        base + "/api/v1/mock/users",
                        "GET",
                        List.of("Assuming an API is only a database", "Confusing an API specification with its physical server implementation"),
                        List.of("What does API stand for and how does a REST API differ from RPC or SOAP?", "Explain the difference between an API and a Webhook.")
                ),
                new LearningTopicDto(
                        "what-is-http",
                        "What is HTTP?",
                        "Core Fundamentals",
                        "Hypertext Transfer Protocol (HTTP) is the foundational request-response application-layer protocol used to transmit web pages, media, and API data across the Internet.",
                        "Think of postal mailing standards: whenever you mail an envelope, you write the destination address on top, return address on back, and affix a stamp. HTTP standardizes headers, methods, and body so any computer can read the message.",
                        "GET /index.html HTTP/1.1\nHost: example.com\nAccept: text/html",
                        base + "/api/v1/mock/users/1",
                        "GET",
                        List.of("Thinking HTTP retains session state automatically (it is inherently stateless)", "Assuming HTTP encrypts traffic (HTTPS adds TLS encryption)"),
                        List.of("Why is HTTP called a stateless protocol?", "What is the difference between HTTP/1.1 and HTTP/2?")
                ),
                new LearningTopicDto(
                        "client-and-server",
                        "What are Client and Server?",
                        "Architecture",
                        "In the client-server architecture, the client initiates requests (e.g. browser, mobile app, API Guardian), and the server listens, processes business logic, and returns responses.",
                        "A customer at an ATM (the client) requesting cash, and the bank mainframe computer (the server) validating the account balance and dispensing bills.",
                        "Browser sends HTTP request to Spring Boot -> Spring Boot processes -> Returns JSON",
                        base + "/api/v1/health",
                        "GET",
                        List.of("Putting secret API keys or business logic inside client code where users can inspect it"),
                        List.of("Explain client-server separation of concerns.", "How does server-side rendering differ from client-side SPA rendering?")
                ),
                new LearningTopicDto(
                        "http-methods",
                        "HTTP Verbs: GET, POST, PUT, PATCH, DELETE",
                        "Methods",
                        "HTTP methods dictate the semantic action desired on a resource. GET retrieves, POST creates, PUT replaces, PATCH partially updates, and DELETE removes.",
                        "GET is reading a book; POST is adding a new chapter; PUT is rewriting the entire page; PATCH is correcting a typo on line 3; DELETE is tearing out the page.",
                        "POST /api/v1/mock/users -> Body: {\"name\": \"Alice\"} -> 201 Created",
                        base + "/api/v1/mock/users",
                        "POST",
                        List.of("Using GET to delete or mutate data (GET should be safe and idempotent)", "Confusing PUT (full replace) with PATCH (partial update)"),
                        List.of("What does idempotency mean in REST and which HTTP methods are idempotent?", "Why should GET requests never mutate state?")
                ),
                new LearningTopicDto(
                        "status-codes",
                        "HTTP Status Codes (200, 201, 400, 401, 403, 404, 500)",
                        "Protocol",
                        "3-digit numbers returned by servers to summarize the outcome: 1xx Informational, 2xx Success, 3xx Redirection, 4xx Client Error, 5xx Server Error.",
                        "Traffic lights: Green (200 OK) proceed; Yellow detour (301 Moved); Red violation (403 Forbidden); Power failure at the intersection (500 Server Error).",
                        "200 OK, 201 Created, 400 Bad Request, 401 Unauthorized, 404 Not Found, 500 Server Error",
                        base + "/api/v1/mock/error/bad-request",
                        "GET",
                        List.of("Returning 200 OK when a request failed and embedding error inside the JSON body", "Using 401 (missing identity) instead of 403 (identity known but forbidden)"),
                        List.of("What is the difference between 401 Unauthorized and 403 Forbidden?", "When should an API return 204 No Content vs 200 OK?")
                ),
                new LearningTopicDto(
                        "headers-params-body",
                        "Headers, Query Parameters, and Request Bodies",
                        "Request Anatomy",
                        "Headers carry metadata (Authorization, Content-Type); Query parameters filter or paginate URLs (?page=2&sort=asc); Request bodies carry data payloads for POST/PUT.",
                        "An envelope: the address and postage stamp are headers; sticky notes requesting extra napkins are query params; the letter inside the envelope is the request body.",
                        "GET /users?role=ADMIN\nHeader: Authorization: Bearer <token>",
                        base + "/api/v1/mock/users",
                        "GET",
                        List.of("Passing sensitive passwords or credit card numbers in URL query parameters (they appear in server logs and browser history!)"),
                        List.of("Why should sensitive information never be passed in query parameters?", "What is the purpose of the 'Content-Type' and 'Accept' headers?")
                ),
                new LearningTopicDto(
                        "what-is-json",
                        "What is JSON?",
                        "Data Formats",
                        "JavaScript Object Notation (JSON) is a lightweight, human-readable text format for structured data exchange, consisting of key-value pairs and arrays.",
                        "A standardized index card with labeled fields: Name: Alice, Age: 28, Skills: ['Java', 'React'].",
                        "{\n  \"id\": 1,\n  \"name\": \"Alice\",\n  \"active\": true\n}",
                        base + "/api/v1/mock/users/1",
                        "GET",
                        List.of("Trailing commas after the last item (invalid in strict JSON)", "Using single quotes instead of double quotes around keys"),
                        List.of("Why has JSON largely superseded XML in modern REST APIs?", "How do you parse and serialize JSON in Java Spring Boot?")
                ),
                new LearningTopicDto(
                        "what-is-assertion",
                        "What is an API Assertion?",
                        "Testing",
                        "An assertion is a verifiable statement of truth in automated tests. If the actual value equals the expected value, the test passes; otherwise, it fails.",
                        "A quality inspector measuring a manufactured bolt with a caliper: 'The bolt diameter must equal exactly 10mm ± 0.1mm'.",
                        "assert(response.statusCode == 200);\nassert(response.body.users.length > 0);",
                        base + "/api/v1/mock/users",
                        "GET",
                        List.of("Testing only the status code without verifying the response payload structure", "Writing fragile assertions dependent on volatile timestamps"),
                        List.of("What is the difference between positive and negative testing in APIs?", "How does JSONPath simplify asserting deeply nested fields?")
                ),
                new LearningTopicDto(
                        "test-cases-suites",
                        "What are API Test Suites?",
                        "Testing",
                        "A test suite is a collection of related test cases executed together in a sequence to ensure regression safety and end-to-end functionality across endpoints.",
                        "A pre-flight checklist that an airplane pilot executes before takeoff, checking engine, fuel, flaps, and instruments in order.",
                        "Suite: User Registration Flow -> [Step 1: Create User] -> [Step 2: Verify User Exists] -> [Step 3: Delete User]",
                        base + "/api/v1/mock/users",
                        "GET",
                        List.of("Making test cases mutually dependent so failure of one corrupts downstream tests"),
                        List.of("How do you design independent, idempotent integration tests?", "What is CI/CD automated regression testing?")
                ),
                new LearningTopicDto(
                        "latency-and-performance",
                        "Response Time, Latency, and SLAs",
                        "Performance",
                        "Response time is the total duration elapsed between sending the first byte of a request and receiving the final byte of the response.",
                        "The time between when you click 'Order' on an online store and when the delivery van arrives at your doorstep.",
                        "Response Time: 142ms (Target SLA: < 200ms)",
                        base + "/api/v1/mock/delayed",
                        "GET",
                        List.of("Measuring performance only on localhost without testing real-world network latency"),
                        List.of("What is the difference between latency and throughput?", "Explain the difference between p95, p99, and average response times.")
                ),
                new LearningTopicDto(
                        "authentication-authorization",
                        "Authentication vs Authorization",
                        "Security",
                        "Authentication verifies WHO you are (e.g. username/password, JWT, OAuth). Authorization determines WHAT actions you are permitted to perform (e.g. roles, scopes).",
                        "Your passport proves your citizenship (Authentication); the visa stamped inside proves you have permission to work in the country (Authorization).",
                        "Header: Authorization: Bearer <jwt_token>",
                        base + "/api/v1/mock/error/unauthorized",
                        "GET",
                        List.of("Using symmetric HMAC secrets with low entropy", "Storing raw unhashed passwords in the database"),
                        List.of("Explain how JWT works (Header, Payload, Signature).", "What is OAuth 2.0 and what are its standard grant types?")
                ),
                new LearningTopicDto(
                        "api-endpoints-rest",
                        "What is an API Endpoint?",
                        "Architecture",
                        "An endpoint is the specific digital location (URL) where an API receives requests for a particular resource or functionality.",
                        "A numbered door in a hotel hallway: Door 101 is Room 101, Door 102 is Room 102.",
                        "https://api.example.com/v1/customers/42/orders",
                        base + "/api/v1/mock/users/1",
                        "GET",
                        List.of("Naming endpoints with verbs (e.g. /getUser) instead of plural nouns (e.g. /users) in RESTful designs"),
                        List.of("What makes an API RESTful according to Roy Fielding's architectural constraints?", "Explain resource-oriented URI design principles.")
                )
        );
    }

    @GetMapping("/topics")
    public ResponseEntity<ApiResponse<List<LearningTopicDto>>> getTopics(HttpServletRequest request) {
        String base = resolveBaseUrl(request);
        List<LearningTopicDto> resolved = topicTemplates.stream()
                .map(t -> withResolvedEndpoint(t, base))
                .toList();
        return ResponseEntity.ok(ApiResponse.success(resolved));
    }

    @GetMapping("/topics/{id}")
    public ResponseEntity<ApiResponse<LearningTopicDto>> getTopicById(@PathVariable String id, HttpServletRequest request) {
        LearningTopicDto topic = topicTemplates.stream()
                .filter(t -> t.getId().equalsIgnoreCase(id))
                .findFirst()
                .orElseThrow(() -> new ResourceNotFoundException("LearningTopic", id));
        return ResponseEntity.ok(ApiResponse.success(withResolvedEndpoint(topic, resolveBaseUrl(request))));
    }

    private String resolveBaseUrl(HttpServletRequest request) {
        if (!publicBaseUrl.isEmpty()) {
            return publicBaseUrl;
        }
        try {
            return ServletUriComponentsBuilder.fromRequestUri(request)
                    .replacePath(null)
                    .replaceQuery(null)
                    .build()
                    .toUriString();
        } catch (Exception e) {
            return "";
        }
    }

    private LearningTopicDto withResolvedEndpoint(LearningTopicDto t, String base) {
        String endpoint = t.getTryItEndpoint() != null
                ? t.getTryItEndpoint().replace(BASE_PLACEHOLDER, base)
                : null;
        return new LearningTopicDto(
                t.getId(),
                t.getTitle(),
                t.getCategory(),
                t.getPlainExplanation(),
                t.getAnalogy(),
                t.getPracticalExample(),
                endpoint,
                t.getTryItMethod(),
                t.getCommonMistakes(),
                t.getInterviewQuestions()
        );
    }
}
