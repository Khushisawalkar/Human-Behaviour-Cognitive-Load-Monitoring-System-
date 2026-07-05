package com.cognitiveload.monitoring.service;

import com.cognitiveload.monitoring.model.BehaviorData;
import org.springframework.stereotype.Component;

@Component
public class BasicComputationStrategy implements ComputationStrategy {

    @Override
    public double computeCognitiveLoadScore(BehaviorData data) {
        // A mock implementation: Cognitive load is higher when typing is slow, error rate is high, 
        // and mouse movement is erratic.
        double speedFactor = 0;
        if (data.getTypingSpeedWpm() != null && data.getTypingSpeedWpm() > 0) {
            speedFactor = (100.0 / data.getTypingSpeedWpm()) * 20; // Lower speed = higher load
        }

        double errorFactor = (data.getErrorRatePercentage() != null) ? data.getErrorRatePercentage() * 2 : 0;
        double mouseFactor = (data.getMouseMovementScore() != null) ? data.getMouseMovementScore() * 0.5 : 0;

        double score = speedFactor + errorFactor + mouseFactor;
        
        // Normalize to 0-100
        return Math.min(100.0, Math.max(0.0, score));
    }

    @Override
    public String determineFatigueLevel(double score) {
        if (score < 30) return "LOW";
        if (score < 70) return "MODERATE";
        return "HIGH";
    }
}
