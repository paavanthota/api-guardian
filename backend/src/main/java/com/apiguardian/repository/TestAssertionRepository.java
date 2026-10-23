package com.apiguardian.repository;

import com.apiguardian.entity.TestAssertion;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TestAssertionRepository extends JpaRepository<TestAssertion, Long> {
    List<TestAssertion> findByTestCaseId(Long testCaseId);
}
