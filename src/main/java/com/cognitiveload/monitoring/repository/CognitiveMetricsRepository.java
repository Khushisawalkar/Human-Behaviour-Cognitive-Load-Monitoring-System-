package com.cognitiveload.monitoring.repository;

import com.cognitiveload.monitoring.model.CognitiveMetrics;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface CognitiveMetricsRepository extends JpaRepository<CognitiveMetrics, Long> {
    List<CognitiveMetrics> findByUserIdOrderByTimestampDesc(String userId);
}
