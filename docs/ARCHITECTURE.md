# Architecture & Technical Design — API Guardian

API Guardian is built as a modular full-stack application separating concerns between a responsive React 18 TypeScript frontend, a secure Spring Boot 3 Java backend, a relational MySQL database with Flyway versioning, and an intelligent provider-agnostic AI debugging engine.

---

## 1. System Architecture Diagram

```mermaid
flowchart TD
    subgraph Client["Presentation Tier (React 18 + Vite)"]
        UI["Developer Dashboard & SPA"]
        TesterView["API Tester & JSON Viewer"]
        AiView["AI Debugger Panel"]
        SuiteView["Automated Test Builder"]
        AnalyticsView["Observability & Recharts"]
    end

    subgraph Backend["Application Tier (Spring Boot 3 + Java 17+)"]
        Controller["REST Controllers (/api/v1)"]
        SSRF["SSRF Security & DNS Validator"]
        ExecEngine["HttpExecutionService (Java HttpClient)"]
        TestEngine["TestEngineService (Jayway JsonPath)"]
        AiEngine["AiDebuggingService (Strategy Pattern)"]
        AnalyticsEngine["AnalyticsService (JPA Aggregations)"]
        Sanitizer["SensitiveDataSanitizer (Token Redaction)"]
    end

    subgraph DataTier["Data Tier"]
        MySQL[("MySQL 8/9 Database")]
        Flyway["Flyway Schema Migrations"]
    end

    subgraph External["External Services"]
        TargetAPI["Target HTTP/HTTPS APIs"]
        LLM["AI Provider (OpenAI / Anthropic / Gemini)"]
        FallbackAI["Deterministic Expert Rule Engine"]
    end

    UI --> Controller
    TesterView --> Controller
    AiView --> Controller
    SuiteView --> Controller
    AnalyticsView --> Controller

    Controller --> SSRF
    SSRF --> ExecEngine
    ExecEngine --> Sanitizer
    ExecEngine --> TargetAPI
    ExecEngine --> MySQL

    Controller --> TestEngine
    TestEngine --> ExecEngine
    TestEngine --> MySQL

    Controller --> AiEngine
    AiEngine --> Sanitizer
    AiEngine -->|Configured| LLM
    AiEngine -->|Fallback/No Key| FallbackAI
    AiEngine --> MySQL

    Controller --> AnalyticsEngine
    AnalyticsEngine --> MySQL
    Flyway --> MySQL
```

---

## 2. Java Backend Package Architecture

The backend implements a clean layered design:

```
com.apiguardian
├── config/              # CORS, WebMvc, and Jackson Object Mapper configurations
├── controller/          # REST Endpoints (/api/v1/health, /requests, /collections, /tests, /ai, /analytics, /mock)
├── service/             # Business Logic (HttpExecutionService, CollectionService, TestEngineService, AnalyticsService)
├── repository/          # Spring Data JPA Repositories (CRUD & native aggregations)
├── entity/              # Relational Entities (ApiCollection, SavedRequest, RequestHistory, TestSuite, TestRun, etc.)
├── dto/                 # Request/Response Data Contracts (Separating DB entities from public API)
├── mapper/              # EntityDtoMapper (Entity <-> DTO translation with Jackson parsing)
├── security/            # SsrfValidator, SensitiveDataSanitizer, and IP/DNS verification filters
├── exception/           # ApiException, SsrfSecurityException, ResourceNotFoundException, GlobalExceptionHandler
├── validation/          # Bean Validation constraints
├── client/              # Java 11+ HttpClient configuration and socket timeouts
├── ai/                  # AiDebuggingService interface, PrimaryAiDebuggingService, RuleBasedDebuggingService
└── analytics/           # KPI calculations and time-series aggregation logic
```

### Layer Responsibilities

1. **Controllers (`controller/`)**: Accept HTTP inputs, perform `@Valid` input validation, invoke services, and wrap outputs in a unified `ApiResponse<T>` envelope.
2. **Services (`service/`)**: Coordinate workflows, evaluate test assertions, orchestrate HTTP dispatch, and manage database transactions (`@Transactional`).
3. **Security (`security/`)**: The `SsrfValidator` resolves hostnames to all associated IP addresses before socket creation and blocks private RFC 1918 subnets, loopback interfaces, and cloud metadata endpoints (`169.254.169.254`).
4. **AI Strategy (`ai/`)**: The `AiDebuggingService` interface enables zero-cost local rule-based diagnostics out-of-the-box, with transparent fallback indicators and optional external LLM integration.
5. **Repositories (`repository/`)**: Spring Data JPA interfaces handle high-performance querying and time-series aggregation over indexed columns.

---

## 3. Database Entity Relationship (ER) Diagram

```mermaid
erDiagram
    API_COLLECTIONS ||--o{ SAVED_REQUESTS : "contains"
    API_COLLECTIONS ||--o{ TEST_SUITES : "groups"
    TEST_SUITES ||--o{ TEST_CASES : "contains"
    TEST_SUITES ||--o{ TEST_RUNS : "executes"
    TEST_CASES ||--o{ TEST_ASSERTIONS : "defines"
    TEST_RUNS ||--o{ TEST_ASSERTION_RESULTS : "records"

    API_COLLECTIONS {
        bigint id PK
        varchar name
        text description
        boolean is_demo
        timestamp created_at
        timestamp updated_at
    }

    SAVED_REQUESTS {
        bigint id PK
        bigint collection_id FK
        varchar name
        varchar method
        varchar url
        text headers_json
        text query_params_json
        longtext body
        text description
        timestamp created_at
    }

    REQUEST_HISTORY {
        bigint id PK
        varchar method
        varchar url
        text request_headers_json
        longtext request_body
        int status_code
        varchar status_text
        text response_headers_json
        longtext response_body
        bigint response_time_ms
        bigint response_size_bytes
        boolean is_error
        text error_message
        timestamp created_at
    }

    TEST_SUITES {
        bigint id PK
        bigint collection_id FK
        varchar name
        text description
        timestamp created_at
    }

    TEST_CASES {
        bigint id PK
        bigint test_suite_id FK
        varchar name
        varchar method
        varchar url
        text headers_json
        longtext body
        int execution_order
    }

    TEST_ASSERTIONS {
        bigint id PK
        bigint test_case_id FK
        varchar type
        varchar target_property
        varchar operator
        varchar expected_value
    }

    TEST_RUNS {
        bigint id PK
        bigint test_suite_id FK
        varchar suite_name
        int total_tests
        int passed_tests
        int failed_tests
        int total_assertions
        int passed_assertions
        int failed_assertions
        bigint total_duration_ms
        varchar status
        timestamp created_at
    }

    TEST_ASSERTION_RESULTS {
        bigint id PK
        bigint test_run_id FK
        bigint test_case_id
        varchar test_case_name
        varchar assertion_type
        varchar target_property
        varchar operator
        varchar expected_value
        varchar actual_value
        boolean passed
        text message
    }

    AI_ANALYSIS_HISTORY {
        bigint id PK
        int status_code
        text error_message
        varchar request_url
        varchar provider_used
        text summary
        text likely_causes_json
        text suggested_fixes_json
        text beginner_explanation
        double confidence_score
        timestamp created_at
    }
```

---

## 4. Controlled Demo Endpoints (`/api/v1/mock/**`)

To guarantee immediate demonstrability without dependency on third-party public APIs, the backend embeds mock endpoints:

- `GET /api/v1/mock/users`: Simulates a user repository returning JSON arrays and headers.
- `GET /api/v1/mock/users/{id}`: Returns user `#1` or triggers `404 Not Found` if `id > 10`.
- `POST /api/v1/mock/users`: Returns `201 Created` with a new user ID and timestamps.
- `GET /api/v1/mock/error/bad-request`: Returns `400 Bad Request` missing parameter error.
- `GET /api/v1/mock/error/unauthorized`: Returns `401 Unauthorized` auth error.
- `GET /api/v1/mock/error/forbidden`: Returns `403 Forbidden` permission error.
- `GET /api/v1/mock/error/server-error`: Returns `500 Internal Server Error` database timeout.
- `GET /api/v1/mock/delayed`: Returns `200 OK` after 1200ms latency to test SLA assertions.
