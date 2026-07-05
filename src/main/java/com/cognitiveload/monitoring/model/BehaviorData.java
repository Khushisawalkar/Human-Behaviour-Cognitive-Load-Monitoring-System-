package com.cognitiveload.monitoring.model;

import jakarta.persistence.*;
import lombok.Data;
import lombok.NoArgsConstructor;
import lombok.AllArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(name = "behavior_data")
@Data
@NoArgsConstructor
@AllArgsConstructor
public class BehaviorData {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "user_id", nullable = false)
    private String userId;

    @Column(name = "timestamp", nullable = false)
    private LocalDateTime timestamp;

    @Column(name = "typing_speed_wpm")
    private Double typingSpeedWpm;

    @Column(name = "error_rate_percentage")
    private Double errorRatePercentage;

    @Column(name = "mouse_movement_score")
    private Double mouseMovementScore;

    @Column(name = "interaction_duration_ms")
    private Long interactionDurationMs;
}
