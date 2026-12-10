package com.apiguardian.controller;

import com.apiguardian.dto.ApiResponse;
import com.apiguardian.dto.PagedResponseDto;
import com.apiguardian.dto.RequestHistoryDto;
import com.apiguardian.entity.RequestHistory;
import com.apiguardian.exception.ResourceNotFoundException;
import com.apiguardian.mapper.EntityDtoMapper;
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
    private final EntityDtoMapper mapper;

    public RequestHistoryController(RequestHistoryRepository historyRepository, EntityDtoMapper mapper) {
        this.historyRepository = historyRepository;
        this.mapper = mapper;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<PagedResponseDto<RequestHistoryDto>>> getHistory(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(required = false) String method,
            @RequestParam(required = false) Integer statusCode,
            @RequestParam(required = false) Boolean errorOnly
    ) {
        int safePage = Math.max(0, page);
        int safeSize = Math.min(Math.max(1, size), 100);
        Pageable pageable = PageRequest.of(safePage, safeSize, Sort.by("createdAt").descending());
        String normalizedMethod = (method != null && !method.trim().isEmpty())
                ? method.trim().toUpperCase()
                : null;
        boolean errorsOnlyFlag = Boolean.TRUE.equals(errorOnly);

        Page<RequestHistoryDto> result = historyRepository.searchHistory(
                normalizedMethod, statusCode, errorsOnlyFlag, pageable)
                .map(mapper::toRequestHistoryDto);

        return ResponseEntity.ok(ApiResponse.success(mapper.toPagedResponse(result)));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<RequestHistoryDto>> getHistoryById(@PathVariable Long id) {
        RequestHistory history = historyRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("RequestHistory", id));
        return ResponseEntity.ok(ApiResponse.success(mapper.toRequestHistoryDto(history)));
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
    public ResponseEntity<ApiResponse<Map<String, Object>>> clearHistory(
            @RequestParam(defaultValue = "false") boolean confirm,
            @RequestHeader(value = "X-Confirm-Purge", required = false) String confirmHeader
    ) {
        boolean confirmed = confirm || "true".equalsIgnoreCase(confirmHeader);
        if (!confirmed) {
            throw new IllegalArgumentException(
                    "Explicit confirmation (?confirm=true or X-Confirm-Purge: true) is required to purge all execution history.");
        }
        long count = historyRepository.count();
        historyRepository.deleteAll();
        return ResponseEntity.ok(ApiResponse.success(Map.of("cleared", true, "count", count)));
    }
}
