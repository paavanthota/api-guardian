package com.apiguardian.repository;

import com.apiguardian.entity.TestSuite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestSuiteRepository extends JpaRepository<TestSuite, Long> {
    List<TestSuite> findAllByOrderByCreatedAtDesc();
    List<TestSuite> findByCollectionIdOrderByCreatedAtDesc(Long collectionId);
}
