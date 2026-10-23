package com.apiguardian.controller;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.time.Instant;
import java.util.*;

@RestController
@RequestMapping("/api/v1/mock")
public class MockApiController {

    @GetMapping("/users")
    public ResponseEntity<Map<String, Object>> getUsers() {
        List<Map<String, Object>> users = List.of(
                Map.of("id", 1, "name", "Alice Chen", "email", "alice@example.com", "role", "ADMIN", "active", true),
                Map.of("id", 2, "name", "Bob Martin", "email", "bob@example.com", "role", "DEVELOPER", "active", true),
                Map.of("id", 3, "name", "Carol Davis", "email", "carol@example.com", "role", "QA_ENGINEER", "active", false)
        );

        Map<String, Object> response = new HashMap<>();
        response.put("status", "success");
        response.put("total", users.size());
        response.put("page", 1);
        response.put("users", users);
        response.put("serverTime", Instant.now().toString());

        return ResponseEntity.ok()
                .header("X-API-Version", "v1.0")
                .header("Cache-Control", "no-cache")
                .body(response);
    }

    @GetMapping("/users/{id}")
    public ResponseEntity<?> getUserById(@PathVariable Long id) {
        if (id > 10) {
            Map<String, Object> err = new HashMap<>();
            err.put("error", "NOT_FOUND");
            err.put("message", "User with ID " + id + " does not exist");
            err.put("timestamp", Instant.now().toString());
            return ResponseEntity.status(HttpStatus.NOT_FOUND).body(err);
        }

        Map<String, Object> user = Map.of(
                "id", id,
                "name", "Alice Chen",
                "email", "alice@example.com",
                "role", "ADMIN",
                "active", true,
                "profile", Map.of("department", "Engineering", "location", "San Francisco")
        );
        return ResponseEntity.ok(user);
    }

    @PostMapping("/users")
    public ResponseEntity<Map<String, Object>> createUser(@RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> created = new HashMap<>();
        created.put("id", 101);
        created.put("name", payload != null && payload.containsKey("name") ? payload.get("name") : "New Developer");
        created.put("email", payload != null && payload.containsKey("email") ? payload.get("email") : "dev101@example.com");
        created.put("role", payload != null && payload.containsKey("role") ? payload.get("role") : "DEVELOPER");
        created.put("active", true);
        created.put("createdAt", Instant.now().toString());

        return ResponseEntity.status(HttpStatus.CREATED)
                .header("Location", "/api/v1/mock/users/101")
                .body(created);
    }

    @PutMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> updateUser(@PathVariable Long id, @RequestBody(required = false) Map<String, Object> payload) {
        Map<String, Object> updated = new HashMap<>();
        updated.put("id", id);
        updated.put("name", payload != null && payload.containsKey("name") ? payload.get("name") : "Updated User");
        updated.put("updatedAt", Instant.now().toString());
        updated.put("status", "UPDATED");
        return ResponseEntity.ok(updated);
    }

    @DeleteMapping("/users/{id}")
    public ResponseEntity<Map<String, Object>> deleteUser(@PathVariable Long id) {
        return ResponseEntity.ok(Map.of(
                "id", id,
                "deleted", true,
                "message", "User with id " + id + " was deleted successfully"
        ));
    }

    @GetMapping("/error/bad-request")
    public ResponseEntity<Map<String, Object>> badRequest() {
        return ResponseEntity.status(HttpStatus.BAD_REQUEST).body(Map.of(
                "status", 400,
                "error", "MISSING_REQUIRED_PARAMETER",
                "message", "The query parameter 'api_token' or JSON property 'account_id' is required.",
                "documentation_url", "https://apiguardian.dev/docs/errors/400"
        ));
    }

    @GetMapping("/error/unauthorized")
    public ResponseEntity<Map<String, Object>> unauthorized() {
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of(
                "status", 401,
                "error", "UNAUTHORIZED_ACCESS",
                "message", "Bearer token is invalid, expired, or missing in 'Authorization' header.",
                "hint", "Add header 'Authorization: Bearer <valid_token>'"
        ));
    }

    @GetMapping("/error/forbidden")
    public ResponseEntity<Map<String, Object>> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of(
                "status", 403,
                "error", "INSUFFICIENT_PERMISSIONS",
                "message", "Current caller lacks 'admin:write' scope to mutate this resource."
        ));
    }

    @GetMapping("/error/not-found")
    public ResponseEntity<Map<String, Object>> notFound() {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of(
                "status", 404,
                "error", "RESOURCE_NOT_FOUND",
                "message", "Requested endpoint /api/v1/mock/orders/9999 was not found on this server."
        ));
    }

    @GetMapping("/error/server-error")
    public ResponseEntity<Map<String, Object>> serverError() {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "status", 500,
                "error", "DATABASE_CONNECTION_POOL_EXHAUSTED",
                "message", "Unable to acquire JDBC connection from HikariPool within 30000ms. Database server may be overloaded.",
                "traceId", "err-" + UUID.randomUUID().toString().substring(0, 8)
        ));
    }

    @GetMapping("/delayed")
    public ResponseEntity<Map<String, Object>> delayed() {
        try {
            Thread.sleep(1200);
        } catch (InterruptedException ignored) {}

        return ResponseEntity.ok(Map.of(
                "message", "Response returned after 1200ms latency",
                "timestamp", Instant.now().toString()
        ));
    }
}
