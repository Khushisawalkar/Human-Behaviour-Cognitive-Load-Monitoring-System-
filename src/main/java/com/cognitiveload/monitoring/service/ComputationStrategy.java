package com.cognitiveload.monitoring.service;

import com.cognitiveload.monitoring.model.BehaviorData;

public interface ComputationStrategy {
    double computeCognitiveLoadScore(BehaviorData data);
    String determineFatigueLevel(double score);
}
