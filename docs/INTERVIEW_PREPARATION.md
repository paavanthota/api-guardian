# Interview Preparation & Project Walkthrough — API Guardian

This document provides a placement-ready interview guide to help you explain API Guardian confidently to technical recruiters, engineering managers, and software architects.

---

## 1. The 30-Second Elevator Pitch

> *"API Guardian is a full-stack developer platform built with Java 17, Spring Boot 3, MySQL 9, and React 18 that combines automated API testing with AI-assisted debugging and strict security protections. It allows developers to test HTTP requests, run assertion suites, diagnose failures with beginner-friendly AI explanations, and monitor API reliability through real analytics. To prevent vulnerabilities common in API proxies, I engineered a server-side SSRF firewall that blocks access to internal subnets and cloud metadata endpoints."*

---

## 2. 5-Minute Technical Deep Dive

When an interviewer asks: *"Tell me about the architecture of API Guardian and your technical decisions"*, structure your answer into 4 pillars:

1. **Layered Backend Architecture (Spring Boot 3)**:
   - *"I used a clean layered architecture with Controllers, Services, Repositories, DTOs, Mappers, and a Global Exception Handler. By strictly separating JPA entities from REST DTOs, the internal database schema is completely decoupled from the public API contract."*
2. **Critical SSRF Security Shield**:
   - *"Because an API testing tool forwards HTTP requests, it is vulnerable to Server-Side Request Forgery (SSRF). I built a custom `SsrfValidator` that parses URIs, validates allowed ports, and resolves the hostname using Java's `InetAddress`. It blocks loopback (`127.0.0.1`), private RFC 1918 networks, and cloud metadata IPs (`169.254.169.254`). I also disabled automatic HTTP redirects to prevent redirect-based SSRF bypasses."*
3. **Provider-Agnostic AI Strategy Pattern**:
   - *"I defined an `AiDebuggingService` interface. When an API returns a 4xx or 5xx error, API Guardian redacts sensitive authorization tokens and passes the error to the AI engine. If no external API key is configured, it automatically activates a deterministic expert rule-based fallback that generates root-cause hypotheses, analogies, and corrected requests without incurring API costs."*
4. **Automated Testing & Real Observability**:
   - *"I implemented an assertion engine supporting status code, latency SLAs, headers, and Jayway JsonPath field checks. All execution metrics (pass rates, status code breakdowns, and latency percentiles) are stored in MySQL using Flyway migrations and aggregated into real-time analytics with Recharts."*

---

## 3. Top 15 Technical Interview Questions & Answers

### Q1: What is SSRF and how did you prevent it in API Guardian?
**Answer**: SSRF occurs when an attacker tricks a backend server into making requests to internal or unauthorized resources. In API Guardian, I implemented server-side validation:
- Enforcing HTTP/HTTPS protocols only.
- Rejecting unauthorized ports via an allowlist (`80`, `443`, `8080`, `8081`).
- Resolving DNS hostnames and blocking any IP matching loopback (`127.0.0.0/8`), private subnets (`10.x`, `172.16.x`, `192.168.x`), or cloud metadata (`169.254.169.254`).
- Setting `HttpClient.Redirect.NEVER` to stop redirect-based bypasses.

### Q2: Why did you use DTOs instead of exposing JPA entities directly?
**Answer**: Exposing JPA entities directly creates tight coupling between the database schema and API clients. It can cause infinite recursion during JSON serialization with bidirectional relationships (`@OneToMany` / `@ManyToOne`), accidentally leak sensitive database columns, and break backwards compatibility if table columns are renamed. DTOs provide clean, versioned contracts.

### Q3: What is the difference between idempotent and non-idempotent HTTP methods?
**Answer**: An HTTP method is idempotent if the side-effects of multiple identical requests are the same as for a single request. `GET`, `PUT`, `DELETE`, and `HEAD` are idempotent. `POST` is not idempotent because repeating the request creates multiple resources.

### Q4: How does Jayway JsonPath work for API assertions?
**Answer**: Jayway JsonPath is a query language for JSON, similar to XPath for XML. It allows extracting nested values like `$.users[0].id` or `$.status` without writing custom deserialization classes for every target response schema.

### Q5: How did you design the AI service to work without a paid API key?
**Answer**: I applied the Strategy Pattern with an `AiDebuggingService` interface. The primary service checks if an API key is present. If missing or if the external provider times out, it delegates to `RuleBasedDebuggingService`, which analyzes the status code and error messages deterministically, returning structured fixes and transparently marking `fallbackActive = true`.

### Q6: What is DNS rebinding and how does your application address it?
**Answer**: DNS rebinding occurs when an attacker's domain initially resolves to a harmless public IP to pass a security check, but subsequent connections resolve to a private IP (e.g. `127.0.0.1`). In API Guardian, DNS validation is performed immediately prior to socket connection, and redirect following is disabled.

### Q7: Why use Flyway instead of Hibernate's `ddl-auto=update`?
**Answer**: `ddl-auto=update` is dangerous in production because Hibernate cannot reliably handle column renames, drop constraints, or execute data transformations without data loss. Flyway provides deterministic, version-controlled SQL migration scripts that run in sequence and record applied migrations in a `flyway_schema_history` table.

### Q8: What is the difference between 401 Unauthorized and 403 Forbidden?
**Answer**:
- `401 Unauthorized`: Authentication is required and has failed or has not been provided. The client can retry with valid credentials.
- `403 Forbidden`: The server understood the request and knows the caller's identity, but the caller lacks permission or scope to access the resource. Re-authenticating with the same user will not help.

### Q9: How do you handle secrets and sensitive data in logs and history?
**Answer**: I built `SensitiveDataSanitizer`. It inspects request headers and regex-matches JSON body fields against sensitive keywords (`Authorization`, `cookie`, `apiKey`, `password`, `secret`). Before writing to MySQL or transmitting to AI providers, it masks the values with `[REDACTED]`.

### Q10: How does connection pooling improve API and database performance?
**Answer**: Establishing a TCP handshake and TLS session for every HTTP request or MySQL transaction is expensive. API Guardian utilizes HikariCP for database connection pooling and reusable Java `HttpClient` connections, reducing latency from hundreds of milliseconds to under 20ms for warmed connections.

### Q11: What is the difference between average and median (p50) latency?
**Answer**: Average latency can be heavily distorted by a single massive outlier (e.g. one 10-second timeout skews the average for 100 fast requests). Median (50th percentile) represents the typical user experience where exactly half of requests were faster and half were slower.

### Q12: Why did you choose Vite over Create React App (CRA)?
**Answer**: CRA is deprecated and relies on Webpack, which bundles the entire application before starting the dev server. Vite uses native ES modules (ESM) in modern browsers, delivering near-instant hot module replacement (HMR) and fast build times using Rollup/esbuild.

### Q13: How does API Guardian handle API timeouts?
**Answer**: The user or default timeout (e.g. 10,000ms) is passed to Java's `HttpRequest.Builder.timeout()`. If the remote server fails to respond within the timeframe, an `HttpTimeoutException` is caught, returning `504 Gateway Timeout` and a clear error message instead of hanging the server thread.

### Q14: How does CORS work and how is it configured in this application?
**Answer**: Cross-Origin Resource Sharing (CORS) is a browser security mechanism that blocks web pages from making AJAX requests to a different domain, port, or protocol unless the server sends explicit `Access-Control-Allow-Origin` headers. In API Guardian, `CorsConfig` explicitly permits `http://localhost:5174`, `http://localhost:5175`, and `http://localhost:3000` with credentials.

### Q15: If you had 3 more months, what would you add next?
**Answer**:
1. WebSocket and GraphQL testing support.
2. Scheduled cron monitors with webhook alerts (Slack/Discord/PagerDuty).
3. OAuth 2.0 PKCE and mTLS authentication flows.
4. Distributed load testing (generating 10,000 requests/sec with k6 or Gatling).
