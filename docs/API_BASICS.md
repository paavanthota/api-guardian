# API Fundamentals — Beginner Guide to HTTP & REST

Welcome to the **API Guardian Beginner Guide**. This guide explains core web and API concepts in plain, accessible language with diagrams, practical analogies, and interview notes.

---

## 1. What is an API?

An **API** (Application Programming Interface) is a set of rules and protocols that allows two software programs to communicate with each other over a network.

### The Restaurant Waiter Analogy
- **You (The Client)**: You sit at a table, look at the menu, and decide what meal you want.
- **The Kitchen (The Server)**: The kitchen prepares and stores all the food, ingredients, and recipes.
- **The Waiter (The API)**: You cannot walk directly into the kitchen and grab food. Instead, you give your order to the waiter. The waiter brings your order to the kitchen, and when the chef finishes cooking, the waiter brings the meal back to your table.

```
+----------------+          HTTP Request          +-------------------+          Target Query          +-----------------+
|  React Client  |  --------------------------->  | Spring Boot Proxy |  ----------------------------> |  Target API DB  |
|  (The Customer)|  <---------------------------  |   (The Waiter)    |  <---------------------------- |  (The Kitchen)  |
+----------------+          HTTP Response         +-------------------+          JSON Result           +-----------------+
```

---

## 2. The HTTP Request-Response Lifecycle

Every time you type a URL or click "Send Request" in API Guardian, a 6-step lifecycle occurs:

1. **User Action**: You input a URL (e.g., `https://api.example.com/users`), select a method (`GET`), and click **Send**.
2. **Frontend Dispatch**: React packages the method, URL, headers, and payload into a JSON DTO and sends it to the Spring Boot backend (`POST /api/v1/requests/execute`).
3. **SSRF Validation**: Before connecting to the target, Spring Boot resolves the domain's DNS IP addresses and verifies that the destination is NOT a loopback, private RFC 1918 address, or cloud metadata IP (`169.254.169.254`).
4. **Target Execution**: The backend uses Java's `HttpClient` to dispatch the HTTP packet over TLS to the remote server.
5. **Response Received**: The remote server responds with a 3-digit status code (e.g. `200 OK`), headers, and a body payload.
6. **Audit & UI Presentation**: Spring Boot sanitizes authorization credentials, saves the record to MySQL (`request_history`), and returns the response DTO to React, which renders formatted JSON and latency metrics.

---

## 3. HTTP Methods (Verbs)

HTTP methods define the action you want to perform on a resource:

| Method | Semantic Action | Is Safe? | Is Idempotent? | Real-World Analogy |
|---|---|---|---|---|
| **GET** | Retrieve a resource | **Yes** (Never mutates data) | **Yes** | Reading a book chapter |
| **POST** | Create a new resource | No | No | Adding a new chapter to the book |
| **PUT** | Replace an entire resource | No | **Yes** | Completely rewriting the entire page |
| **PATCH**| Partially update a resource | No | No | Correcting a single typo on line 4 |
| **DELETE**| Remove a resource | No | **Yes** | Tearing out the page |

> **Idempotency Explained**: An operation is **idempotent** if performing it multiple times yields the same final system state as performing it once. For example, deleting resource `#42` once or ten times leaves `#42` absent.

---

## 4. HTTP Status Code Categories

HTTP status codes are 3-digit standardized integers returned by the server:

- **1xx (Informational)**: Request received, continuing process (e.g., `101 Switching Protocols`).
- **2xx (Success)**: Action was received, understood, and accepted.
  - `200 OK`: Standard success response.
  - `201 Created`: Resource successfully created (common on `POST`).
  - `204 No Content`: Action succeeded, but response body is intentionally empty.
- **3xx (Redirection)**: Client must take additional action to complete request.
  - `301 Moved Permanently`: Resource has a new permanent URL.
  - `304 Not Modified`: Cached copy remains valid.
- **4xx (Client Errors)**: The request contains bad syntax or cannot be fulfilled.
  - `400 Bad Request`: Syntax error or missing mandatory fields.
  - `401 Unauthorized`: Missing or invalid authentication token.
  - `403 Forbidden`: Identity known, but caller lacks permissions.
  - `404 Not Found`: Target endpoint or resource ID does not exist.
  - `429 Too Many Requests`: Rate limit exceeded.
- **5xx (Server Errors)**: The server failed to fulfill an apparently valid request.
  - `500 Internal Server Error`: Unhandled server exception or crash.
  - `502 Bad Gateway`: Reverse proxy could not reach upstream server.
  - `503 Service Unavailable`: Server overloaded or down for maintenance.
  - `504 Gateway Timeout`: Upstream service took too long to answer.

---

## 5. Request Anatomy: Headers, Query Parameters, and Body

```
POST /api/v1/users?notify=true HTTP/1.1                <-- Method, Path, and Query Parameter (?notify=true)
Host: api.example.com                                 <-- Header: Target Host
Content-Type: application/json                         <-- Header: Data format of the payload
Authorization: Bearer eyJhbGciOiJIUz...              <-- Header: Authentication token

{                                                     <-- Request Body (Payload)
  "name": "Dinesh Thota",
  "role": "SOFTWARE_ENGINEER"
}
```

- **Query Parameters**: Key-value pairs appended after `?` in the URL, separated by `&`. Used for filtering, sorting, and pagination (e.g. `?page=2&limit=50&sort=desc`). **Never pass passwords or tokens in query parameters!**
- **Headers**: Key-value metadata describing the request or client (e.g. `User-Agent`, `Accept`, `Authorization`).
- **Request Body**: The data payload sent during state-changing operations (`POST`, `PUT`, `PATCH`). Typically formatted as JSON.

---

## 6. What is an API Assertion?

An **assertion** is a programmatic sanity check in automated testing. It defines an expected truth about the response:

```json
{
  "type": "STATUS_CODE",
  "operator": "EQUALS",
  "expectedValue": "200"
}
```

If the server returns `200`, the assertion **PASSES**. If it returns `500`, the assertion **FAILS** and API Guardian displays the exact delta (`Expected 200 but received 500`).
