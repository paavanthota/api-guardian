package com.apiguardian.service;

import com.apiguardian.dto.CollectionDto;
import com.apiguardian.dto.SavedRequestDto;
import com.apiguardian.entity.ApiCollection;
import com.apiguardian.entity.SavedRequest;
import com.apiguardian.entity.TestSuite;
import com.apiguardian.exception.ApiException;
import com.apiguardian.exception.ResourceNotFoundException;
import com.apiguardian.mapper.EntityDtoMapper;
import com.apiguardian.repository.ApiCollectionRepository;
import com.apiguardian.repository.SavedRequestRepository;
import com.apiguardian.repository.TestSuiteRepository;
import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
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
    private final TestSuiteRepository testSuiteRepository;
    private final EntityDtoMapper mapper;

    @Value("${app.public-base-url:}")
    private String publicBaseUrl;

    @Value("${server.port:8081}")
    private int serverPort;

    public CollectionService(ApiCollectionRepository collectionRepository,
                             SavedRequestRepository savedRequestRepository,
                             TestSuiteRepository testSuiteRepository,
                             EntityDtoMapper mapper) {
        this.collectionRepository = collectionRepository;
        this.savedRequestRepository = savedRequestRepository;
        this.testSuiteRepository = testSuiteRepository;
        this.mapper = mapper;
    }

    private String resolveDemoBaseUrl() {
        if (publicBaseUrl != null && !publicBaseUrl.trim().isEmpty()) {
            return publicBaseUrl.trim().replaceAll("/+$", "");
        }
        return "http://localhost:" + serverPort;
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

            String base = resolveDemoBaseUrl();
            saveDemoRequest(savedDemo, "List All Users (200 OK)", "GET", base + "/api/v1/mock/users", null, null, null, "Fetches list of active users with pagination");
            saveDemoRequest(savedDemo, "Create Developer User (201 Created)", "POST", base + "/api/v1/mock/users",
                    Map.of("Content-Type", "application/json"),
                    null,
                    "{\"name\": \"Dinesh Thota\", \"email\": \"dinesh@example.com\", \"role\": \"FULL_STACK_ARCHITECT\"}",
                    "Simulates user creation with JSON payload");
            saveDemoRequest(savedDemo, "Simulate Bad Request (400)", "GET", base + "/api/v1/mock/error/bad-request", null, null, null, "Demonstrates missing required parameters");
            saveDemoRequest(savedDemo, "Simulate Missing Token (401)", "GET", base + "/api/v1/mock/error/unauthorized", null, null, null, "Demonstrates authentication failure");
            saveDemoRequest(savedDemo, "Simulate Database Pool Timeout (500)", "GET", base + "/api/v1/mock/error/server-error", null, null, null, "Demonstrates server internal error");
            saveDemoRequest(savedDemo, "Simulate Latency Check (Delayed 1200ms)", "GET", base + "/api/v1/mock/delayed", null, null, null, "Simulates network latency to test response time assertions");
            log.info("Demo Collection seeded successfully with 6 requests.");
        } else if (publicBaseUrl != null && !publicBaseUrl.trim().isEmpty()) {
            String normalizedPublicBase = publicBaseUrl.trim().replaceAll("/+$", "");
            collectionRepository.findAll().stream()
                    .filter(ApiCollection::isDemo)
                    .forEach(demoColl -> {
                        List<SavedRequest> demoReqs = savedRequestRepository.findByCollectionIdOrderByCreatedAtDesc(demoColl.getId());
                        for (SavedRequest req : demoReqs) {
                            if (req.getUrl() != null && req.getUrl().matches("^https?://(localhost|127\\.0\\.0\\.1)(:\\d+)?/api/v1/mock.*")) {
                                int idx = req.getUrl().indexOf("/api/v1/mock");
                                req.setUrl(normalizedPublicBase + req.getUrl().substring(idx));
                                savedRequestRepository.save(req);
                            }
                        }
                    });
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
        String trimmedName = dto.getName().trim();
        if (collectionRepository.existsByNameIgnoreCase(trimmedName)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_COLLECTION",
                    "A collection named '" + trimmedName + "' already exists.");
        }
        ApiCollection entity = new ApiCollection();
        entity.setName(trimmedName);
        entity.setDescription(dto.getDescription());
        entity.setDemo(false);
        ApiCollection saved = collectionRepository.save(entity);
        return mapper.toCollectionDto(saved, 0);
    }

    @Transactional
    public CollectionDto updateCollection(Long id, CollectionDto dto) {
        ApiCollection entity = collectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", id));
        if (entity.isDemo()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "DEMO_COLLECTION_PROTECTED",
                    "The pre-seeded demo collection cannot be modified.");
        }
        String trimmedName = dto.getName().trim();
        if (collectionRepository.existsByNameIgnoreCaseAndIdNot(trimmedName, id)) {
            throw new ApiException(HttpStatus.CONFLICT, "DUPLICATE_COLLECTION",
                    "Another collection named '" + trimmedName + "' already exists.");
        }
        entity.setName(trimmedName);
        entity.setDescription(dto.getDescription());
        ApiCollection saved = collectionRepository.save(entity);
        long count = savedRequestRepository.countByCollectionId(saved.getId());
        return mapper.toCollectionDto(saved, count);
    }

    @Transactional
    public void deleteCollection(Long id) {
        ApiCollection entity = collectionRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Collection", id));
        if (entity.isDemo()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "DEMO_COLLECTION_PROTECTED",
                    "The pre-seeded demo collection cannot be deleted.");
        }
        List<TestSuite> linkedSuites = testSuiteRepository.findByCollectionIdOrderByCreatedAtDesc(id);
        if (!linkedSuites.isEmpty()) {
            for (TestSuite suite : linkedSuites) {
                suite.setCollection(null);
            }
            testSuiteRepository.saveAll(linkedSuites);
            testSuiteRepository.flush();
        }
        collectionRepository.delete(entity);
    }

    public List<SavedRequestDto> getRequestsByCollection(Long collectionId) {
        if (!collectionRepository.existsById(collectionId)) {
            throw new ResourceNotFoundException("Collection", collectionId);
        }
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
            collection = collectionRepository.findById(dto.getCollectionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Collection", dto.getCollectionId()));
            if (collection.isDemo()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DEMO_COLLECTION_PROTECTED",
                        "Cannot add requests to the pre-seeded demo collection.");
            }
        }
        SavedRequest entity = mapper.toSavedRequestEntity(dto, collection);
        entity.setName(dto.getName().trim());
        entity.setMethod(dto.getMethod().trim().toUpperCase());
        entity.setUrl(dto.getUrl().trim());
        SavedRequest saved = savedRequestRepository.save(entity);
        return mapper.toSavedRequestDto(saved);
    }

    @Transactional
    public SavedRequestDto updateSavedRequest(Long id, SavedRequestDto dto) {
        SavedRequest existing = savedRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SavedRequest", id));
        if (existing.getCollection() != null && existing.getCollection().isDemo()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "DEMO_COLLECTION_PROTECTED",
                    "Requests inside the pre-seeded demo collection cannot be modified.");
        }

        if (dto.getCollectionId() != null) {
            ApiCollection coll = collectionRepository.findById(dto.getCollectionId())
                    .orElseThrow(() -> new ResourceNotFoundException("Collection", dto.getCollectionId()));
            if (coll.isDemo()) {
                throw new ApiException(HttpStatus.FORBIDDEN, "DEMO_COLLECTION_PROTECTED",
                        "Cannot move a saved request into the pre-seeded demo collection.");
            }
            existing.setCollection(coll);
        }
        existing.setName(dto.getName().trim());
        existing.setMethod(dto.getMethod().trim().toUpperCase());
        existing.setUrl(dto.getUrl().trim());
        existing.setHeadersJson(mapper.toJson(dto.getHeaders()));
        existing.setQueryParamsJson(mapper.toJson(dto.getQueryParams()));
        existing.setBody(dto.getBody());
        existing.setDescription(dto.getDescription());

        SavedRequest saved = savedRequestRepository.save(existing);
        return mapper.toSavedRequestDto(saved);
    }

    @Transactional
    public void deleteSavedRequest(Long id) {
        SavedRequest existing = savedRequestRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("SavedRequest", id));
        if (existing.getCollection() != null && existing.getCollection().isDemo()) {
            throw new ApiException(HttpStatus.FORBIDDEN, "DEMO_COLLECTION_PROTECTED",
                    "Requests inside the pre-seeded demo collection cannot be deleted.");
        }
        savedRequestRepository.delete(existing);
    }
}
