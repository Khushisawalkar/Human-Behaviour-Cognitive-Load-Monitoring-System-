package com.cognitiveload.monitoring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "cognitive_metrics")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CognitiveMetrics {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "cognitive_load_score", nullable = false)
    private Double cognitiveLoadScore;

    @Column(name = "fatigue_level")
    private String fatigueLevel;

    @OneToOne(cascade = CascadeType.ALL)
    @JoinColumn(name = "behavior_data_id", referencedColumnName = "id")
    private BehaviorData behaviorData;
}
