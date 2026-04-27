package com.example.waste_management_web.repository;

import com.example.waste_management_web.entity.RecyclingRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RecyclingRequestRepository extends JpaRepository<RecyclingRequest, Long> {
    List<RecyclingRequest> findByUserIdOrderByCreatedAtDesc(Long userId);
}
