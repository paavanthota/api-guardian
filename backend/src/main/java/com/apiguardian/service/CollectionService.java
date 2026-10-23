package com.apiguardian.service;

import com.apiguardian.dto.CollectionDto;
import com.apiguardian.dto.SavedRequestDto;
import com.apiguardian.entity.ApiCollection;
import com.apiguardian.entity.SavedRequest;
import com.apiguardian.exception.ResourceNotFoundException;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.ApiCollectionRepository;
import com.apiguardian.repository.SavedRequestRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class CollectionService {

    private static final Logger log = LoggerFactory.getLogger(CollectionService.class);

    private final ApiCollectionRepository collectionRepository;
    private final SavedRequestRepository savedRequestRepository;
    private final EntityDtoMapper mapper;

    public CollectionService(ApiCollectionRepository collectionRepository,
                             SavedRequestRepository savedRequestRepository,
                             EntityDtoMapper mapper) {
        this.collectionRepository = collectionRepository;
        this.savedRequestRepository = savedRequestRepository;
        this.mapper = mapper;
    }

    @PostConstruct
    public void initDemoCollection() {
        if (collectionRepository.count() == 0) {
            log.info("No collections found. Seeding pre-configured Demo Collection...");
            ApiCollection demo = new ApiCollection();
            demo.setName("Demo Suite — Mock User Management API");
            demo.setDescription("Preconfigured safe mock collection demonstrating GET, POST, PUT, DELETE, and error scenarios.");
            demo.setDemo(true);
            ApiCollection savedDemo = collectionRepository.save(demo);

            saveDemoRequest(savedDemo, "List All Users (200 OK)", "GET", "http://localhost:8081/api/v1/mock/users", null, null, null, "Fetches list of active users with pagination");
            saveDemoRequest(savedDemo, "Create Developer User (201 Created)", "POST", "http://localhost:8081/api/v1/mock/users",
                    Map.of("Content-Type", "application/json"),
                    null,
                    "{\"name\": \"Dinesh Thota\", \"email\": \"dinesh@example.com\", \"role\": \"FULL_STACK_ARCHITECT\"}",
                    "Simulates user creation with JSON payload");
            saveDemoRequest(savedDemo, "Simulate Bad Request (400)", "GET", "http://localhost:8081/api/v1/mock/error/bad-request", null, null, null, "Demonstrates missing required parameters");
            saveDemoRequest(savedDemo, "Simulate Missing Token (401)", "GET", "http://localhost:8081/api/v1/mock/error/unauthorized", null, null, null, "Demonstrates authentication failure");
            saveDemoRequest(savedDemo, "Simulate Database Pool Timeout (500)", "GET", "http://localhost:8081/api/v1/mock/error/server-error", null, null, null, "Demonstrates server internal error");
            saveDemoRequest(savedDemo, "Simulate Latency Check (Delayed 1200ms)", "GET", "http://localhost:8081/api/v1/mock/delayed", null, null, null, "Simulates network latency to test response time assertions");
            log.info("Demo Collection seeded successfully with 6 requests.");
        }
    }

    private void saveDemoRequest(ApiCollection collection, String name, String method, String url,
                                 Map<String, String> headers, Map<String, String> queryParams, String body, String description) {
        SavedRequest req = new SavedRequest();
        req.setCollection(collection);
        req.setName(name);
        req.setMethod(method);
        req.setUrl(url);
        req.setHeadersJson(mapper.toJson(headers));
        req.setQueryParamsJson(mapper.toJson(queryParams));
        req.setBody(body);
        req.setDescription(description);
        savedRequestRepository.save(req);
    }

    public List<CollectionDto> getAllCollections() {
        return collectionRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(c -> {
                    long count = savedRequestRepository.countByCollectionId(c.getId());
                    return mapper.toCollectionDto(c, count);
                })
                .collect(Collectors.toList());
    }

    public CollectionDto getCollectionById(Long id) {
        ApiCollection c = collectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", id));
        long count = savedRequestRepository.countByCollectionId(c.getId());
        return mapper.toCollectionDto(c, count);
    }

    @Transactional
    public CollectionDto createCollection(CollectionDto dto) {
        ApiCollection entity = new ApiCollection();
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        entity.setDemo(false);
        ApiCollection saved = collectionRepository.save(entity);
        return mapper.toCollectionDto(saved, 0);
    }

    @Transactional
    public CollectionDto updateCollection(Long id, CollectionDto dto) {
        ApiCollection entity = collectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", id));
        entity.setName(dto.getName());
        entity.setDescription(dto.getDescription());
        ApiCollection saved = collectionRepository.save(entity);
        long count = savedRequestRepository.countByCollectionId(saved.getId());
        return mapper.toCollectionDto(saved, count);
    }

    @Transactional
    public void deleteCollection(Long id) {
        if (!collectionRepository.existsById(id)) {
            throw new ResourceNotFoundException("Collection", id);
        }
        collectionRepository.deleteById(id);
    }

    public List<SavedRequestDto> getRequestsByCollection(Long collectionId) {
        return savedRequestRepository.findByCollectionIdOrderByCreatedAtDesc(collectionId).stream()
                .map(mapper::toSavedRequestDto)
                .collect(Collectors.toList());
    }

    public List<SavedRequestDto> getAllSavedRequests() {
        return savedRequestRepository.findAllByOrderByCreatedAtDesc().stream()
                .map(mapper::toSavedRequestDto)
                .collect(Collectors.toList());
    }

    @Transactional
    public SavedRequestDto saveRequest(SavedRequestDto dto) {
        ApiCollection collection = null;
        if (dto.getCollectionId() != null) {
            collection = collectionRepository.findById(dto.getCollectionId()).orElse(null);
        }
        SavedRequest entity = mapper.toSavedRequestEntity(dto, collection);
        SavedRequest saved = savedRequestRepository.save(entity);
        return mapper.toSavedRequestDto(saved);
    }

    @Transactional
    public SavedRequestDto updateSavedRequest(Long id, SavedRequestDto dto) {
        SavedRequest existing = savedRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SavedRequest", id));

        if (dto.getCollectionId() != null) {
            ApiCollection coll = collectionRepository.findById(dto.getCollectionId()).orElse(null);
            existing.setCollection(coll);
        }
        existing.setName(dto.getName());
        existing.setMethod(dto.getMethod());
        existing.setUrl(dto.getUrl());
        existing.setHeadersJson(mapper.toJson(dto.getHeaders()));
        existing.setQueryParamsJson(mapper.toJson(dto.getQueryParams()));
        existing.setBody(dto.getBody());
        existing.setDescription(dto.getDescription());

        SavedRequest saved = savedRequestRepository.save(existing);
        return mapper.toSavedRequestDto(saved);
    }

    @Transactional
    public void deleteSavedRequest(Long id) {
        if (!savedRequestRepository.existsById(id)) {
            throw new ResourceNotFoundException("SavedRequest", id);
        }
        savedRequestRepository.deleteById(id);
    }
}
