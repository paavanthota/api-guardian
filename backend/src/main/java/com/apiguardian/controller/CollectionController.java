package com.apiguardian.controller;

import com.apiguardian.dto.ApiResponse;
import com.apiguardian.dto.CollectionDto;
import com.apiguardian.dto.SavedRequestDto;
import com.apiguardian.service.CollectionService;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/collections")
public class CollectionController {

    private final CollectionService collectionService;

    public CollectionController(CollectionService collectionService) {
        this.collectionService = collectionService;
    }

    @GetMapping
    public ResponseEntity<ApiResponse<List<CollectionDto>>> getAllCollections() {
        return ResponseEntity.ok(ApiResponse.success(collectionService.getAllCollections()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ApiResponse<CollectionDto>> getCollectionById(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(collectionService.getCollectionById(id)));
    }

    @PostMapping
    public ResponseEntity<ApiResponse<CollectionDto>> createCollection(@Valid @RequestBody CollectionDto dto) {
        return ResponseEntity.ok(ApiResponse.success(collectionService.createCollection(dto)));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ApiResponse<CollectionDto>> updateCollection(@PathVariable Long id, @Valid @RequestBody CollectionDto dto) {
        return ResponseEntity.ok(ApiResponse.success(collectionService.updateCollection(id, dto)));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteCollection(@PathVariable Long id) {
        collectionService.deleteCollection(id);
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true, "id", id)));
    }

    @GetMapping("/{id}/requests")
    public ResponseEntity<ApiResponse<List<SavedRequestDto>>> getRequestsByCollection(@PathVariable Long id) {
        return ResponseEntity.ok(ApiResponse.success(collectionService.getRequestsByCollection(id)));
    }

    @PostMapping("/requests")
    public ResponseEntity<ApiResponse<SavedRequestDto>> saveRequest(@Valid @RequestBody SavedRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.success(collectionService.saveRequest(dto)));
    }

    @PutMapping("/requests/{id}")
    public ResponseEntity<ApiResponse<SavedRequestDto>> updateSavedRequest(@PathVariable Long id, @Valid @RequestBody SavedRequestDto dto) {
        return ResponseEntity.ok(ApiResponse.success(collectionService.updateSavedRequest(id, dto)));
    }

    @DeleteMapping("/requests/{id}")
    public ResponseEntity<ApiResponse<Map<String, Object>>> deleteSavedRequest(@PathVariable Long id) {
        collectionService.deleteSavedRequest(id);
        return ResponseEntity.ok(ApiResponse.success(Map.of("deleted", true, "id", id)));
    }
}
