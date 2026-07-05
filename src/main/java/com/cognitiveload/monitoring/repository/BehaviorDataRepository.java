package com.cognitiveload.monitoring.repository;

import com.cognitiveload.monitoring.model.BehaviorData;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface BehaviorDataRepository extends JpaRepository<BehaviorData, Long> {
}
