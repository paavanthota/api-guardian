package com.apiguardian.controller;

import com.apiguardian.dto.ApiResponse;
import com.apiguardian.dto.RequestExecutionDto;
import com.apiguardian.dto.ResponseExecutionDto;
import com.apiguardian.service.HttpExecutionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/requests")
public class RequestExecutionController {

    private final HttpExecutionService executionService;

    public RequestExecutionController(HttpExecutionService executionService) {
        this.executionService = executionService;
    }

    @PostMapping("/execute")
    public ResponseEntity<ApiResponse<ResponseExecutionDto>> execute(@Valid @RequestBody RequestExecutionDto requestDto) {
        ResponseExecutionDto result = executionService.executeRequest(requestDto);
        return ResponseEntity.ok(ApiResponse.success(result));
    }
}
