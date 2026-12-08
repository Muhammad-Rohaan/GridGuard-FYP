package com.fyp.gridguard.Routes;

import com.fyp.gridguard.Models.Substation;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import com.fyp.gridguard.DTOs.SubstationsRequestDTO;

import java.util.List;

public abstract class SubstationRoutes {
    public abstract ResponseEntity<String> addSubstation(@RequestBody SubstationsRequestDTO substation);
    public abstract ResponseEntity<List<Substation>> fetchAllSubstations();
    public abstract ResponseEntity<String> updateSubstation(
            @PathVariable Long substationId,
            @RequestBody SubstationsRequestDTO substation);
    public abstract ResponseEntity<String> deleteSubstation(@PathVariable Long substationId);
}
