package com.apiguardian.repository;

import com.apiguardian.entity.TestRun;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface TestRunRepository extends JpaRepository<TestRun, Long> {
    Page<TestRun> findAllByOrderByCreatedAtDesc(Pageable pageable);
    List<TestRun> findTop50ByOrderByCreatedAtDesc();
    List<TestRun> findByTestSuiteIdOrderByCreatedAtDesc(Long testSuiteId);

    @Query("SELECT COUNT(tr) FROM TestRun tr WHERE (:since IS NULL OR tr.createdAt >= :since)")
    long getTotalRunsSince(@Param("since") Instant since);

    @Query("SELECT SUM(tr.totalAssertions) FROM TestRun tr WHERE (:since IS NULL OR tr.createdAt >= :since)")
    Long getTotalAssertionsEvaluatedSince(@Param("since") Instant since);

    @Query("SELECT SUM(tr.passedAssertions) FROM TestRun tr WHERE (:since IS NULL OR tr.createdAt >= :since)")
    Long getTotalAssertionsPassedSince(@Param("since") Instant since);
}
