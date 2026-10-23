# Automated Testing & Assertion Guide — API Guardian

This guide explains how to design automated tests, write robust assertions, and execute backend and frontend test suites in API Guardian.

---

## 1. Automated Assertion Types

API Guardian supports 6 built-in assertion types for validating HTTP API responses:

### 1. `STATUS_CODE`
Verifies the HTTP status code returned by the server.
- **Operators**: `EQUALS`, `NOT_EQUALS`, `LESS_THAN`, `GREATER_THAN`
- **Example**: Type `STATUS_CODE`, Operator `EQUALS`, Expected `200`
- **Negative Testing**: Type `STATUS_CODE`, Operator `EQUALS`, Expected `404` (testing that invalid IDs return 404)

### 2. `RESPONSE_TIME`
Verifies that response duration meets Service Level Agreements (SLAs).
- **Operators**: `LESS_THAN`, `GREATER_THAN`
- **Example**: Type `RESPONSE_TIME`, Operator `LESS_THAN`, Expected `1000ms`

### 3. `HEADER_EXISTS`
Verifies the presence of a critical response header.
- **Target Property**: Header name (e.g., `Content-Type`, `X-Total-Count`, `ETag`)
- **Operator**: `EXISTS`

### 4. `HEADER_EQUALS`
Verifies the value or substring of a response header.
- **Target Property**: Header name (e.g., `Content-Type`)
- **Operators**: `EQUALS`, `CONTAINS`
- **Example**: Target `Content-Type`, Operator `CONTAINS`, Expected `application/json`

### 5. `JSON_EXISTS`
Uses **Jayway JsonPath** to verify that a field exists in the response JSON body.
- **Target Property**: JsonPath expression (e.g. `$.users`, `$.data.id`, `$.items[0]`)
- **Operator**: `EXISTS`

### 6. `JSON_EQUALS`
Evaluates a JsonPath expression and compares the actual extracted value against the expected value.
- **Target Property**: JsonPath expression (e.g. `$.users[0].name`, `$.status`, `$.total`)
- **Operators**: `EQUALS`, `NOT_EQUALS`, `CONTAINS`
- **Example**: Target `$.status`, Operator `EQUALS`, Expected `success`

---

## 2. Jayway JsonPath Quick Reference

| Syntax | Description | Example |
|---|---|---|
| `$` | The root JSON object or array | `$` |
| `.<name>` | Dot-notation child property | `$.user.name` |
| `[<number>]` | Array index | `$.users[0]` |
| `[*]` | All elements in an array | `$.users[*].id` |
| `..` | Deep scan for any property | `$..id` |

---

## 3. Running Backend Tests (JUnit 5 & Mockito)

The backend includes unit tests for the SSRF firewall, HTTP execution engine, and Spring application context bootstrapping.

Run all backend tests with Maven:

```bash
cd backend
mvn test
```

Expected output:
```
[INFO] Running com.apiguardian.ApiGuardianApplicationTests
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.apiguardian.security.SsrfValidatorTest
[INFO] Tests run: 5, Failures: 0, Errors: 0, Skipped: 0
[INFO] Running com.apiguardian.service.HttpExecutionServiceTest
[INFO] Tests run: 1, Failures: 0, Errors: 0, Skipped: 0
[INFO] ------------------------------------------------------------------------
[INFO] BUILD SUCCESS
```

---

## 4. Running Frontend Tests (Vitest)

Run frontend component logic tests using Vitest:

```bash
cd frontend
npm run test
```

Expected output:
```
 ✓ src/components/StatusCodeBadge.test.ts (3)
 Test Files  1 passed (1)
 Tests       3 passed (3)
```
