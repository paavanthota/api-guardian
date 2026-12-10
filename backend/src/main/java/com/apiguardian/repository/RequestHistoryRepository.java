package com.apiguardian.repository;

import com.apiguardian.entity.RequestHistory;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface RequestHistoryRepository extends JpaRepository<RequestHistory, Long> {

    @Query("""
            SELECT r FROM RequestHistory r
            WHERE (:method IS NULL OR UPPER(r.method) = UPPER(:method))
              AND (:statusCode IS NULL OR r.statusCode = :statusCode)
              AND (:errorOnly = false OR r.error = true)
            ORDER BY r.createdAt DESC
            """)
    Page<RequestHistory> searchHistory(
            @Param("method") String method,
            @Param("statusCode") Integer statusCode,
            @Param("errorOnly") boolean errorOnly,
            Pageable pageable);

    Page<RequestHistory> findAllByOrderByCreatedAtDesc(Pageable pageable);

    Page<RequestHistory> findByMethodAndStatusCodeAndCreatedAtBetweenOrderByCreatedAtDesc(
            String method, int statusCode, Instant start, Instant end, Pageable pageable);

    Page<RequestHistory> findByMethodOrderByCreatedAtDesc(String method, Pageable pageable);

    Page<RequestHistory> findByStatusCodeOrderByCreatedAtDesc(int statusCode, Pageable pageable);

    Page<RequestHistory> findByErrorTrueOrderByCreatedAtDesc(Pageable pageable);

    long countByErrorTrue();

    @Query("SELECT COUNT(r) FROM RequestHistory r WHERE (:since IS NULL OR r.createdAt >= :since)")
    long countSince(@Param("since") Instant since);

    @Query("SELECT COUNT(r) FROM RequestHistory r WHERE r.error = true AND (:since IS NULL OR r.createdAt >= :since)")
    long countErrorsSince(@Param("since") Instant since);

    @Query("SELECT AVG(r.responseTimeMs) FROM RequestHistory r WHERE (:since IS NULL OR r.createdAt >= :since)")
    Double getAverageResponseTimeSince(@Param("since") Instant since);

    @Query("SELECT r.statusCode, COUNT(r) FROM RequestHistory r WHERE (:since IS NULL OR r.createdAt >= :since) GROUP BY r.statusCode ORDER BY COUNT(r) DESC")
    List<Object[]> getStatusCodeCountsSince(@Param("since") Instant since);

    @Query("SELECT r.method, COUNT(r) FROM RequestHistory r WHERE (:since IS NULL OR r.createdAt >= :since) GROUP BY r.method")
    List<Object[]> getMethodCountsSince(@Param("since") Instant since);

    @Query("SELECT r.url, r.method, AVG(r.responseTimeMs), COUNT(r) FROM RequestHistory r WHERE (:since IS NULL OR r.createdAt >= :since) GROUP BY r.url, r.method ORDER BY AVG(r.responseTimeMs) DESC")
    List<Object[]> getSlowestEndpointsSince(@Param("since") Instant since, Pageable pageable);

    @Query("SELECT r FROM RequestHistory r WHERE (:since IS NULL OR r.createdAt >= :since) ORDER BY r.createdAt ASC")
    List<RequestHistory> findForAnalyticsSince(@Param("since") Instant since);

    List<RequestHistory> findTop100ByOrderByCreatedAtDesc();
}
