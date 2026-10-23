package com.apiguardian.repository;

import com.apiguardian.entity.RequestHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface RequestHistoryRepository extends JpaRepository<RequestHistory, Long> {

    Page<RequestHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<RequestHistory> findByMethodAndStatusCodeAndCreatedAtBetweenOrderByCreatedAtDesc(
            String method, int statusCode, Instant start, Instant end, Pageable pageable);

    Page<RequestHistory> findByMethodOrderByCreatedAtDesc(String method, Pageable pageable);

    Page<RequestHistory> findByStatusCodeOrderByCreatedAtDesc(int statusCode, Pageable pageable);

    Page<RequestHistory> findByErrorTrueOrderByCreatedAtDesc(Pageable pageable);

    long countByErrorTrue();

    @Query("SELECT AVG(r.responseTimeMs) FROM RequestHistory r")
    Double getAverageResponseTime();

    @Query("SELECT r.statusCode, COUNT(r) FROM RequestHistory r GROUP BY r.statusCode ORDER BY COUNT(r) DESC")
    List<Object[]> getStatusCodeCounts();

    @Query("SELECT r.method, COUNT(r) FROM RequestHistory r GROUP BY r.method")
    List<Object[]> getMethodCounts();

    @Query("SELECT r.url, r.method, AVG(r.responseTimeMs), COUNT(r) FROM RequestHistory r GROUP BY r.url, r.method ORDER BY AVG(r.responseTimeMs) DESC")
    List<Object[]> getSlowestEndpoints(Pageable pageable);

    List<RequestHistory> findTop100ByOrderByCreatedAtDesc();
}
