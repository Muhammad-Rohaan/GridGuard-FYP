package com.fyp.gridguard.Models;

import java.time.LocalDateTime;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table(name = "load_readings", indexes = {
        @Index(name = "idx_area_timestamp", columnList = "area_id, recorded_at")
})
@Getter 
@Setter 
@AllArgsConstructor 
@NoArgsConstructor 
@ToString 

/**
 * 
 * LoadReading
 * its for residential till now because right now we have only three areas power consumption data
 * for residential area
 * when other areas added it will be load readings for others... 
 */
public class LoadReading {  // Residential Power consumption, 5s of interval, for telemetry residential readings

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "area_id", nullable = false)
    @ToString.Exclude
    private Areas area;

    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt; // e.g., 2017-01-01 00:00:00

    private Double loadKw;



}