package com.fyp.gridguard.Models;

import jakarta.persistence.*;

import java.time.LocalDateTime;

import lombok.*;

@Entity
@Table(name = "substation_readings", indexes = {
        @Index(name = "idx_substation_timestamp", columnList = "substation_id, recorded_at")
})
@Data // @Data covers @Getter, @Setter, @ToString, @RequiredArgsConstructor
@AllArgsConstructor
@NoArgsConstructor
public class SubstationReadings { // Substation reading

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "reading_id")
    private Long readingId;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "substation_id", nullable = false)
    @ToString.Exclude // Prevents infinite loop in toString() logs
    private Substation substation;

    // Mapped to 'timestamp' in DB, but named recordedAt in Java to avoid reserved words
    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    private Double voltage;
    private Double current;
    private Double loadKw;
    private Double reactiveKvar;
    private Double powerFactor;
    private Double voltageFluct;
    private Double temperature;
    private Double humidity;

}
