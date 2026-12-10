# 🛡️ API Guardian — AI-Powered API Testing & Debugging Platform

> **An advanced, placement-ready, full-stack developer platform designed to test HTTP APIs, evaluate automated regression assertions, diagnose failures with AI, and monitor reliability through real-time observability.**

[![Java](https://img.shields.io/badge/Java-17%2B%20LTS-orange.svg)](https://www.oracle.com/java/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.3.4-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![MySQL](https://img.shields.io/badge/MySQL-8%20%2F%209-blue.svg)](https://www.mysql.com/)
[![React](https://img.shields.io/badge/React-18-61dafb.svg)](https://react.dev/)
[![TypeScript](https://img.shields.io/badge/TypeScript-5.6-blue.svg)](https://www.typescriptlang.org/)
[![Tailwind CSS](https://img.shields.io/badge/Tailwind-3.4-38bdf8.svg)](https://tailwindcss.com/)
[![Security](https://img.shields.io/badge/Security-SSRF%20Firewall%20Active-emerald.svg)](#security-architecture)

---

## 📌 Executive Summary

**API Guardian** is a developer tool and observability dashboard inspired by modern testing suites. It provides an intuitive workspace for testing RESTful endpoints, organizing saved requests into collections, running multi-step assertion suites, and receiving actionable root-cause hypotheses for HTTP failures via an intelligent, provider-agnostic AI debugging assistant.

Unlike simple UI prototypes or mocked demos, API Guardian is a **fully functional, real-world full-stack platform**:
- Every request is dispatched through a hardened **Spring Boot 3 server-side proxy** with active **SSRF firewall validation**.
- All metrics on the **Dashboard** and **Analytics** pages are computed directly from **MySQL relational execution history**, with zero fabricated metrics.
- The **AI Debugging Engine** works out-of-the-box with a zero-cost, deterministic rule-based fallback, and supports live LLM providers (OpenAI, Anthropic, Gemini) via environment variables.

---

## 🏗️ System Architecture

```mermaid
flowchart TD
    subgraph Browser["User Browser"]
        Client["React 18 + TypeScript SPA\n(Vite Dev Server :5175)"]
    end

    subgraph BackendProxy["Spring Boot 3 Backend Server (:8081)"]
        Controller["REST Controllers (/api/v1)"]
        SSRF["SSRF Security & DNS Validator"]
        ExecEngine["HttpExecutionService\n(Java HttpClient)"]
        TestEngine["TestEngineService\n(Jayway JsonPath)"]
        AiEngine["AiDebuggingService\n(Strategy Pattern)"]
        AnalyticsEngine["AnalyticsService\n(JPA Aggregations)"]
        Sanitizer["SensitiveDataSanitizer"]
    end

    subgraph DataStorage["Data Tier"]
        MySQL[("MySQL Database\n(api_guardian)")]
        Flyway["Flyway Schema Migrations (V1)"]
    end

    subgraph Targets["Target Network"]
        PublicAPI["Target Public Web APIs"]
        MockAPI["Controlled Mock Server\n(/api/v1/mock/**)"]
    end

    subgraph AIEngine["AI Diagnostics"]
        LLM["Configured LLM Provider\n(OpenAI / Anthropic / Gemini)"]
        FallbackRules["Deterministic Expert Engine\n(Zero-Cost Fallback)"]
    end

    Client -->|HTTP / REST| Controller
    Controller --> SSRF
    SSRF --> ExecEngine
    ExecEngine --> Sanitizer
    ExecEngine --> PublicAPI
    ExecEngine --> MockAPI
    ExecEngine --> MySQL

    Controller --> TestEngine
    TestEngine --> ExecEngine
    TestEngine --> MySQL

    Controller --> AiEngine
    AiEngine --> Sanitizer
    AiEngine -->|Live API Key| LLM
    AiEngine -->|No Key / Timeout| FallbackRules
    AiEngine --> MySQL

    Controller --> AnalyticsEngine
    AnalyticsEngine --> MySQL
    Flyway --> MySQL
```

---

## 🗄️ Database ER Diagram (Flyway V1 Schema)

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

## ⚡ Key Features

1. **Interactive API Tester**: Execute GET, POST, PUT, PATCH, DELETE, and HEAD requests with custom query parameters, headers, and formatted JSON bodies. View response time (ms), byte size, headers, and formatted JSON.
2. **SSRF Security Firewall**: Server-side URL and DNS resolution validation blocks private RFC 1918 subnets, loopback interfaces (`127.0.0.1`), and cloud metadata endpoints (`169.254.169.254`). Disables automatic redirects to prevent redirect bypasses.
3. **AI Debugging Assistant**: Interprets 4xx and 5xx errors in simple English, generates real-world analogies, provides actionable troubleshooting steps, and creates verifiable corrected request examples.
4. **Automated Assertion Engine**: Supports status code, response time SLAs, header existence, and Jayway JsonPath field checks with detailed actual vs expected comparison.
5. **Real-Time Analytics**: Visualizes execution history, pass rates, status code breakdowns, and latency trends using Recharts powered directly by MySQL queries.
6. **API Learning Center**: 12 comprehensive topics covering HTTP fundamentals, methods, status codes, and security with interactive "Try it yourself" actions.
7. **Pre-Seeded Demo Collection**: Includes 6 safe mock endpoints demonstrating both successful operations and realistic errors (400, 401, 403, 404, 500, and delayed latency).

---

## 💻 Tech Stack & Requirements

- **Backend**: Java 17+ LTS, Spring Boot 3.3.4, Spring Web, Spring Data JPA, Bean Validation, Flyway Migrations, MySQL Connector/J, Jayway JsonPath, JUnit 5, Mockito.
- **Frontend**: React 18, Vite, TypeScript, Tailwind CSS, Lucide React, Recharts.
- **Database**: MySQL 8.0+ / 9.x with Flyway 10 migrations (*MySQL 5.7 is not supported by Flyway 10*).
- **Prerequisites**:
  - JDK 17 or newer (`java -version`)
  - Apache Maven 3.8+ (`mvn -version`)
  - Node.js 18+ and npm (`node -v`, `npm -v`)
  - Running MySQL 8/9 instance (`mysql --version`)

---

## 🚀 Quickstart & Setup Guide

### 1. Clone the Repository
```bash
git clone https://github.com/dineshthota/api-guardian.git
cd "API GUARDIAN"
```

### 2. Configure MySQL Database
Connect to your local MySQL instance and create the database:
```sql
CREATE DATABASE IF NOT EXISTS api_guardian CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
```

### 3. Environment Configuration
Copy `.env.example` to `backend/.env`:
```bash
cp .env.example backend/.env
```
Edit `backend/.env` with your MySQL credentials:
```properties
PORT=8081
DB_URL=jdbc:mysql://localhost:3306/api_guardian?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC
DB_USER=root
DB_PASSWORD=your_password_here
AI_PROVIDER=FALLBACK_RULE_BASED
```

### 4. Start the Spring Boot Backend
```bash
cd backend
mvn spring-boot:run
```
*The backend will automatically apply Flyway migration `V1__init_schema.sql`, seed the Demo Collection, and start on `http://localhost:8081`.*

Verify the backend health check:
```bash
curl http://localhost:8081/api/v1/health
```

### 5. Start the React Frontend
Open a new terminal window:
```bash
cd frontend
npm install
npm run dev
```
*Open `http://localhost:5174` (or the port displayed in your terminal) in your browser.*

---

## 🌐 Production Deployment Guide (Vercel + Cloud Backend + Managed MySQL)

Because **API Guardian** is a three-tier full-stack platform, **Vercel only hosts the static React frontend** — the Java 17 Spring Boot backend and MySQL database must be deployed separately:

1. **Provision Managed MySQL (8.0+ or 9.x)**:
   - Create an `api_guardian` database on a cloud MySQL 8/9 provider (e.g., Railway MySQL, Aiven, AWS RDS). Note: MySQL 5.7 is incompatible with Flyway 10.
   - Enable TLS in the JDBC connection string (`useSSL=true&requireSSL=true&serverTimezone=UTC`).
2. **Deploy the Spring Boot Backend** (`backend/Dockerfile` or `render.yaml`):
   - Deploy `backend/` as a Docker web service on Render, Railway, or Fly.io.
   - Set required environment variables:
     - `PORT=8081`
     - `DB_URL`, `DB_USER`, `DB_PASSWORD`
     - `APP_PUBLIC_BASE_URL=https://<your-backend-domain>`
     - `CORS_ALLOWED_ORIGINS=https://api-guardian-tawny.vercel.app`
     - `CORS_ALLOWED_ORIGIN_PATTERNS=` (leave blank unless preview deployment subdomains are explicitly needed)
     - `APP_API_TOKEN`, `APP_ADMIN_TOKEN` (recommended for public deployments; entered in UI Settings when enabled)
     - `RATE_LIMIT_ENABLED=true`, `RATE_LIMIT_EXECUTE_PER_MIN=60`, `RATE_LIMIT_AI_PER_MIN=20`, `RATE_LIMIT_WRITE_PER_MIN=60`
     - `SSRF_ALLOW_LOOPBACK=false`
     - `AI_PROVIDER=FALLBACK_RULE_BASED` (or `OPENAI` / `ANTHROPIC` / `GEMINI` with `AI_API_KEY`)
   - On startup, Flyway automatically runs `V1__init_schema.sql` and `V2__widen_provider_used.sql` and seeds the safe Demo Collection.
3. **Configure & Redeploy Vercel Frontend**:
   - In Vercel Project Settings → **Environment Variables**, set:
     `VITE_API_URL=https://<your-backend-domain>/api/v1`
   - Set **Root Directory** to `frontend` (uses `frontend/vercel.json` for SPA routing and security headers) and trigger a production redeploy.

---

## 🧪 Running Automated Tests

### Backend Tests (JUnit 5 & Mockito)
Runs SSRF firewall tests, HTTP execution tests, and Spring context bootstrap checks:
```bash
cd backend
mvn test
```

### Frontend Tests (Vitest)
Runs UI logic and status badge tests:
```bash
cd frontend
npm run test
```

---

## 📖 In-Depth Documentation

Detailed guides are available in the `docs/` folder:
- [API Fundamentals & Lifecycle](file:///Users/dineshthota/Desktop/API%20GUARDIAN/docs/API_BASICS.md)
- [Architecture & Database Design](file:///Users/dineshthota/Desktop/API%20GUARDIAN/docs/ARCHITECTURE.md)
- [Automated Testing & Assertion Guide](file:///Users/dineshthota/Desktop/API%20GUARDIAN/docs/TESTING_GUIDE.md)
- [SSRF Firewall & Security Architecture](file:///Users/dineshthota/Desktop/API%20GUARDIAN/docs/SECURITY.md)
- [Interview Preparation & 15 Technical Q&As](file:///Users/dineshthota/Desktop/API%20GUARDIAN/docs/INTERVIEW_PREPARATION.md)

---

## 📝 Resume Project Description

**API Guardian — AI-Powered API Testing & Observability Platform**
*Full-Stack Engineer | Java 17, Spring Boot 3, MySQL 9, Flyway, React 18, TypeScript, Tailwind CSS, Recharts*
- Engineered a full-stack API testing platform featuring server-side request execution, automated assertion suites, and real-time reliability analytics.
- Architected a multi-layer SSRF firewall validating domain DNS resolutions, enforcing port allowlists, and blocking loopback, private RFC 1918, and cloud metadata IPs (`169.254.169.254`).
- Implemented an assertion engine using Jayway JsonPath for deeply nested payload assertions and latency SLA evaluations.
- Built a provider-independent AI debugging service using the Strategy Pattern with deterministic rule-based fallback and sensitive token sanitization.
- Migrated relational schema using Flyway with HikariCP connection pooling, handling request histories, collections, and assertion runs.
