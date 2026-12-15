package com.fyp.gridguard.Models;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fyp.gridguard.Utilities.SubstationProfileType;
import com.fyp.gridguard.Utilities.SubstationStatus;
import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;
import lombok.ToString;

import java.util.List;

@Entity
@Table (name = "substations")
@Getter
@Setter
@AllArgsConstructor
@NoArgsConstructor
@ToString
public class Substation {

    /// Will be updated after Feature Engineering

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "substation_id")
    private Long id;

    @Column(nullable = false, unique = true)
    private String code; // "SUB-RES-01"

    @Column(nullable = false)
    private String name; // Power House

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubstationProfileType profileType;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private SubstationStatus status;

    private Double capacityKw;

    // NEW RELATIONSHIPS
    @OneToMany(mappedBy = "substation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore // Prevents infinite recursion when returning Substation JSON
    private List<Areas> areas;

    @OneToMany(mappedBy = "substation", cascade = CascadeType.ALL, fetch = FetchType.LAZY)
    @JsonIgnore // Prevents infinite recursion (don't load 50k readings by default!)
    private List<SubstationReadings> readings;

    public Substation(String code, String name, SubstationProfileType subProfileType, SubstationStatus status, Double capacityKw) {
        this.code = code;
        this.name = name;
        this.profileType = subProfileType;
        this.status = status;
        this.capacityKw = capacityKw;

    }


}
