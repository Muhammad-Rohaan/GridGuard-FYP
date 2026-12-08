package com.fyp.gridguard.DTOs;

import com.fyp.gridguard.Utilities.SubstationProfileType;
import com.fyp.gridguard.Utilities.SubstationStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
public class SubstationsRequestDTO {

    private String code;
    private String name;
    private SubstationProfileType subProfileType; // e.g., "RESIDENTIAL", "COMMERCIAL", "INDUSTRIAL", "MIXED"
    private SubstationStatus status;         // e.g., "HEALTHY", "WARNING", "CRITICAL"
    private Double capacityKw;    // e.g. 5000.0
    private Double currentLoadKw; // updated by tick engine
}