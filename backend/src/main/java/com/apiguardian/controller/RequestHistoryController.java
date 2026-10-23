package com.apiguardian.controller;

import com.apiguardian.dto.ApiResponse;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.exception.ResourceNotFoundException;
import com.apiguardian.repository.RequestHistoryRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/v1/history")
public class RequestHistoryController {

    private final RequestHistoryRepository historyRepository;

    public RequestHistoryController(RequestHistoryRepository historyRepository) {
        this.historyRepository = historyRepository;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<Page<RequestHistory>>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Integer statusCode,
            @RequestParam(required = false) Boolean errorOnly
    ) {
        Pageable pageable = PageRequest.of(page, size, Sort.by("createdAt").descending());
        Page<RequestHistory> result;

        if (Boolean.TRUE.equals(errorOnly)) {
            result = historyRepository.findByErrorTrueOrderByCreatedAtDesc(pageable);
        } else if (method != null && !method.trim().isEmpty()) {
            result = historyRepository.findByMethodOrderByCreatedAtDesc(method.trim().toUpperCase(), pageable);
        } else if (statusCode != null) {
            result = historyRepository.findByStatusCodeOrderByCreatedAtDesc(statusCode, pageable);
        } else {
            result = historyRepository.findAllByOrderByCreatedAtDesc(pageable);
        }

        return ResponseEntity.ok(ApiResponse.success(result));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RequestHistory>> getHistoryById(@PathVariable Long id) {
        RequestHistory history = historyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RequestHistory", id));
        return ResponseEntity.ok(ApiResponse.success(history));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteHistoryById(@PathVariable Long id) {
        if (!historyRepository.existsById(id)) {
            throw new ResourceNotFoundException("RequestHistory", id);
        }
        historyRepository.deleteById(id);
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true, "id", id)));
    }

    @DeleteMapping
    public ResponseEntity<ApiResponse<Map<String, Object>>> clearHistory() {
        long count = historyRepository.count();
        historyRepository.deleteAll();
        return ResponseEntity.ok(ApiResponse.success(Map.of("cleared", true, "count", count)));
    }
}
