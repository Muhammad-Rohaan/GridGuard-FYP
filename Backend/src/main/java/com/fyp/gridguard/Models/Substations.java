package com.fyp.gridguard.Models;

import com.fyp.gridguard.Utilities.SubstationProfileType;
import com.fyp.gridguard.Utilities.SubstationStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

@Entity
@Table (name = "residential_substation")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Substations {

    /// Will be updated after Feature Engineering

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String code; // "SUB-RES-01"

    @Column(nullable = false)
    private String name; // FB Area

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubstationProfileType profileType; // RESIDENTIAL, COMMERCIAL, etc.

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubstationStatus status;

    private Double capacityKw;

    // Optional: can keep this for quick dashboard loading,
    // but it should be updated whenever a new reading is saved.
//    private Double currentLoadKw;

    public Substations(String code, String name, SubstationProfileType subProfileType, SubstationStatus status, Double capacityKw) {
        this.code = code;
        this.name = name;
        this.profileType = subProfileType;
        this.status = status;
        this.capacityKw = capacityKw;

    }


}
