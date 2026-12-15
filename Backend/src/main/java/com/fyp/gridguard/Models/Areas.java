package com.fyp.gridguard.Models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Entity
@Table(name = "areas")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Areas {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private String name;
    private String code;
    private String type;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "substation_id", nullable = false)
    @JsonIgnore // Prevents recursion back to substation
    private Substation substation;

    private Double currentLoadKw;
    private LocalDateTime updatedAt;

    public Areas(String name, String code, String type, Substation substation, Double currentLoadKw) {
        this.name = name;
        this.code = code;
        this.type = type;
        this.substation = substation;
        this.currentLoadKw = currentLoadKw;
    }

    // public Areas(String name, String code, String type, Long substationId, Double
    // currentLoadKw) {

    // }

    public Areas(String name, String code, String type, Optional<Substation> existingSub, Double currentLoadKw) {
        this.name = name;
        this.code = code;
        this.type = type;
        this.substation = existingSub.orElseThrow(
            () -> new IllegalArgumentException("Substation is required"));
        this.currentLoadKw = currentLoadKw;
    }

    // // Optional: If you want to query load readings from an area
    // @OneToMany(mappedBy = "area", cascade = CascadeType.ALL, fetch =
    // FetchType.LAZY)
    // @JsonIgnore
    // private List<LoadReading> loadReadings;

}
