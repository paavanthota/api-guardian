package com.apiguardian.repository;

import com.apiguardian.entity.SavedRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SavedRequestRepository extends JpaRepository<SavedRequest, Long> {
    List<SavedRequest> findByCollectionIdOrderByCreatedAtDesc(Long collectionId);
    List<SavedRequest> findAllByOrderByCreatedAtDesc();
    long countByCollectionId(Long collectionId);
}
