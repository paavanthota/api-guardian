# API Guardian — Project Implementation Plan

## Overview
**API Guardian** is an enterprise-grade, placement-ready AI-powered API testing & debugging platform designed to help developers test HTTP APIs, inspect responses, detect errors, generate automated test suites, understand failures with AI, and monitor API performance through analytics.

---

## Technical Stack & Architecture

- **Backend**: Java 20 (Target Java 17+ LTS), Spring Boot 3.3.x, Spring Web, Spring Data JPA, Bean Validation, Flyway Migrations, MySQL 8/9, Jayway JsonPath, JUnit 5, Mockito.
- **Frontend**: React 18, Vite, TypeScript, Tailwind CSS, Lucide React icons, Recharts for analytics, Monaco/Lightweight JSON visualizer.
- **AI Engine**: Provider-agnostic AI service interface (`AiDebuggingService`), supporting external LLMs (OpenAI/Anthropic/Gemini compatible REST protocol) with configurable timeouts, sensitive header/secret redaction, and a deterministic rule-based debugging fallback with transparent indicator.
- **Security**: Strict SSRF firewall, IP/DNS resolution verification (blocking 127.0.0.1, private RFC1918, link-local 169.254.0.0/16, cloud metadata, multicast, loopback), safe port allowlist (80, 443, 8080 demo), redirect policy, payload size limits, request timeouts, and credentials redaction.
- **Database**: MySQL relational schema (`api_guardian`) with Flyway migrations for collections, requests, history, test suites, assertions, test runs, and AI analysis history.

---

## Implementation Phases & Status

- [x] **Phase 1: Workspace & Tool Verification, Architecture Blueprint**
  - Verify Java, Maven, Node.js, npm, MySQL versions.
  - Setup directory structure (`backend`, `frontend`, `docs`).
  - Draft `PROJECT_PLAN.md`.

- [x] **Phase 2: Spring Boot Backend Core, Database Schema & Migrations**
  - Setup Maven `pom.xml` with dependencies (Web, JPA, MySQL, Flyway, Validation, Actuator, JsonPath, Test).
  - Configure `application.yml` with environment variable bindings and sensible defaults.
  - Create Flyway migration script `V1__init_schema.sql` (collections, saved requests, request history, test suites, test cases, test runs, assertion results, AI history).
  - Implement Entity, Repository, DTO, and Mapper classes.
  - Create Global Exception Handler (`@ControllerAdvice`) and unified `ApiResponse<T>` envelope.
  - Create Health and System Status endpoints (`/api/v1/health`).
  - Verify Maven compilation and backend boot.

- [x] **Phase 3: Secure API Execution Engine & Request History**
  - Build `SsrfValidator` and `UrlSecurityService` (IP validation, DNS resolution checks, private range blocking, cloud metadata blocking, port filtering).
  - Build `HttpExecutionService` for real HTTP request dispatch (GET, POST, PUT, PATCH, DELETE) with custom headers, query params, timeouts, duration timing, and response size caps.
  - Build Controlled Mock API endpoints (`/api/v1/mock/**`) for guaranteed, safe local demo scenarios (200 OK, 201 Created, 400 Bad Request, 404 Not Found, 500 Server Error, slow latency, auth errors).
  - Implement Request History service and REST endpoints (save, filter, paginate, retrieve, clear).
  - Write unit & integration tests for SSRF validation and request execution.

- [x] **Phase 4: React UI Setup & Core API Tester**
  - Initialize Vite React TypeScript frontend with Tailwind CSS and Lucide icons.
  - Build global layout: Sidebar navigation, Header, Theme switcher (Dark default / Light), status badges.
  - Build **Page A: Landing Page** (Hero, Features, Architecture overview, CTA).
  - Build **Page C: API Tester** (Method selector, URL input, Headers editor, Query params editor, Body editor, Send button, Response stats, Formatted JSON viewer, Raw viewer, Copy/Clear controls, Save to collection modal).
  - Connect API Tester to Backend `/api/v1/requests/execute` and verify end-to-end request-response cycle.

- [x] **Phase 5: Collections & Automated Test Suite Engine**
  - Backend: Collections CRUD & Saved Requests management.
  - Backend: Test Suite execution engine (Status code, response time, header, JSONPath equality & existence assertions).
  - Backend: Test suggestion generator (deriving test cases automatically from actual responses).
  - Seed preconfigured demo collection with safe test cases.
  - Frontend **Page D: Collections** (Create, edit, delete, group requests, run collection).
  - Frontend **Page E: Automated Test Builder** (Create suites, add assertions, run single/suite, view expected vs actual, pass/fail status).

- [x] **Phase 6: AI Debugging Assistant & Smart Fallback**
  - Backend: `AiDebuggingService` interface.
  - Backend: `OpenAiCompatibleAiService` for live LLM providers via env vars (`AI_PROVIDER`, `AI_API_KEY`, `AI_MODEL`, `AI_API_URL`).
  - Backend: Sensitive data redactor (sanitizes Authorization, Bearer tokens, cookies, passwords, API keys before AI payload creation).
  - Backend: `RuleBasedDebuggingService` intelligent fallback (status code diagnostics, common HTTP error root causes, actionable troubleshooting steps, beginner-friendly explanations, suggested fixes).
  - Backend: Deterministic AI-assisted test-case generation.
  - Frontend **Page F: AI Debugging Assistant** (Interactive analysis panel, beginner-friendly toggle, fallback badge, suggested curl/request fix, confidence rating).

- [x] **Phase 7: Real Analytics Engine & Interactive Learning Center**
  - Backend: `AnalyticsService` computing actual SQL-backed metrics (total executions, pass rate, avg/median response time, status code distribution, failure trends, slowest endpoints).
  - Frontend **Page B: Dashboard** (KPI cards, health summary, recent executions, charts via Recharts).
  - Frontend **Page G: Analytics** (Time-range filters, status code breakdowns, response time distributions, suite performance).
  - Frontend **Page H: Learning Center** (12 API topics with plain explanations, real-world analogies, code snippets, "Try it yourself" actions, and interview questions).
  - Frontend **Page I: History** (Full execution log, search/filter, re-run trigger, inspect details, pagination, clear history).
  - Frontend **Page J: Settings** (Theme, AI status, DB health, timeout controls, default headers).

- [x] **Phase 8: Security Hardening, Error Handling & UI Polish**
  - Verify sensitive data masking in logs and history.
  - Responsive layout validation across tablet and desktop.
  - Loading skeletons, toast notifications, confirmation dialogs, keyboard shortcuts.
  - End-to-end audit for zero placeholder buttons and real functional logic.

- [x] **Phase 9: Comprehensive Test Suite & Verification**
  - Run JUnit 5 & Mockito test suites (SSRF validator, Execution service, Test engine, AI fallback, Repositories).
  - Run frontend build (`npm run build`) and test suites (`npm run test`).
  - Execute end-to-end verification workflows:
    - Normal GET/POST requests.
    - SSRF prevention verification (blocking 127.0.0.1 / AWS metadata).
    - Mock endpoint test suites (pass & fail assertions).
    - AI debugging on 404 / 500 error response.
    - Analytics update verification based on database rows.

- [x] **Phase 10: Complete Documentation & Recruiter Demo Script**
  - `README.md` with Mermaid Architecture and ER diagrams, setup guide, resume bullet points, and interview Q&A.
  - `docs/API_BASICS.md`
  - `docs/ARCHITECTURE.md`
  - `docs/TESTING_GUIDE.md`
  - `docs/SECURITY.md`
  - `docs/INTERVIEW_PREPARATION.md`
  - Final delivery report with verification logs and live demo walk-through script.
