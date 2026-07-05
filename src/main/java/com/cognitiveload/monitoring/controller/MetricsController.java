package com.cognitiveload.monitoring.controller;

import com.cognitiveload.monitoring.model.BehaviorData;
import com.cognitiveload.monitoring.model.CognitiveMetrics;
import com.cognitiveload.monitoring.repository.CognitiveMetricsRepository;
import com.cognitiveload.monitoring.service.CognitiveLoadProcessingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/v1/metrics")
@RequiredArgsConstructor
public class MetricsController {

    private final CognitiveLoadProcessingService processingService;
    private final CognitiveMetricsRepository metricsRepository;

    @PostMapping("/ingest")
    public ResponseEntity<CognitiveMetrics> ingestBehaviorData(@RequestBody BehaviorData data) {
        if (data.getUserId() == null || data.getUserId().isEmpty()) {
            return ResponseEntity.badRequest().build();
        }
        
        CognitiveMetrics computedMetrics = processingService.processBehaviorData(data);
        return ResponseEntity.status(HttpStatus.CREATED).body(computedMetrics);
    }

    @GetMapping("/{userId}")
    public ResponseEntity<List<CognitiveMetrics>> getMetricsByUserId(@PathVariable String userId) {
        List<CognitiveMetrics> metrics = metricsRepository.findByUserIdOrderByTimestampDesc(userId);
        if (metrics.isEmpty()) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.ok(metrics);
    }
}
