package com.cognitiveload.monitoring.service;

import com.cognitiveload.monitoring.model.BehaviorData;
import com.cognitiveload.monitoring.model.CognitiveMetrics;
import com.cognitiveload.monitoring.repository.BehaviorDataRepository;
import com.cognitiveload.monitoring.repository.CognitiveMetricsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Service
@RequiredArgsConstructor
public class CognitiveLoadProcessingService {

    private final BehaviorDataRepository behaviorDataRepository;
    private final CognitiveMetricsRepository cognitiveMetricsRepository;
    private final ComputationStrategy computationStrategy;

    @Transactional
    public CognitiveMetrics processBehaviorData(BehaviorData rawData) {
        // Ensure timestamp is present
        if (rawData.getTimestamp() == null) {
            rawData.setTimestamp(LocalDateTime.now());
        }

        // Save raw behavior data first
        BehaviorData savedBehavior = behaviorDataRepository.save(rawData);

        // Compute metrics using the injected strategy
        double loadScore = computationStrategy.computeCognitiveLoadScore(savedBehavior);
        String fatigue = computationStrategy.determineFatigueLevel(loadScore);

        // Build and save the cognitive metrics
        CognitiveMetrics metrics = new CognitiveMetrics();
        metrics.setUserId(savedBehavior.getUserId());
        metrics.setTimestamp(savedBehavior.getTimestamp());
        metrics.setCognitiveLoadScore(loadScore);
        metrics.setFatigueLevel(fatigue);
        metrics.setBehaviorData(savedBehavior);

        return cognitiveMetricsRepository.save(metrics);
    }
}
