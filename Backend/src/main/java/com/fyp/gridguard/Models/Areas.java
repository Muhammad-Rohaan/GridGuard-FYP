package com.fyp.gridguard.Models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.List;

@Entity
@Table (name = "areas")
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

//    // Optional: If you want to query load readings from an area
//    @OneToMany(mappedBy = "area", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
//    @JsonIgnore
//    private List<LoadReading> loadReadings;

}
