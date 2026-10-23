package com.apiguardian.repository;

import com.apiguardian.entity.TestAssertionResult;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestAssertionResultRepository extends JpaRepository<TestAssertionResult, Long> {
    List<TestAssertionResult> findByTestRunId(Long testRunId);
}
