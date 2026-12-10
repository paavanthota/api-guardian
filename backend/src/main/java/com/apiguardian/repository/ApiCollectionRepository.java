package com.apiguardian.repository;

import com.apiguardian.entity.ApiCollection;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ApiCollectionRepository extends JpaRepository<ApiCollection, Long> {
    List<ApiCollection> findAllByOrderByCreatedAtDesc();
    boolean existsByName(String name);
    boolean existsByNameIgnoreCase(String name);
    boolean existsByNameIgnoreCaseAndIdNot(String name, Long id);
}
