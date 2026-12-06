package com.fyp.gridguard.Services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import com.fyp.gridguard.DTOs.SubstationsRequestDTO;
import com.fyp.gridguard.Models.ResidentialSubstation;
import com.fyp.gridguard.Repositories.ResidentialSubstationRepo;

@Service
public class ResidentialSubstationService {

    @Autowired
    private ResidentialSubstationRepo substationRepo;

    // Maps the request fields to a new entity and persists it.
    public String addSubstation(SubstationsRequestDTO substationsRequestDTO) {
        try {
            if (substationsRequestDTO != null) {
                ResidentialSubstation newSubstation = new ResidentialSubstation(
                        substationsRequestDTO.getCode(),
                        substationsRequestDTO.getName(),
                        substationsRequestDTO.getSubProfileType(),
                        substationsRequestDTO.getStatus(),
                        substationsRequestDTO.getCapacityKw(),
                        substationsRequestDTO.getCurrentLoadKw()
                );
                if (substationRepo.count() < 3) {
                    substationRepo.save(newSubstation);
                    System.out.println(substationRepo.count());
                    return "Substation Created";
                } else {
                    return "Already 3 Substation Exists";
                }
            } else {
                return "Send all values.";
            }

        } catch (Exception e) {
            // TODO: handle exception
            throw new RuntimeException(e);
        }
    }

    // Loads all persisted substations for the management list.
    public List<ResidentialSubstation> fetchAllSubstations() {
        try {
            return substationRepo.findAll();
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    // Updates an existing substation and reports whether its ID was found.
    public boolean updateSubstation(Long substationId, SubstationsRequestDTO substationsRequestDTO) {
        return substationRepo.findById(substationId)
                .map(substation -> {
                    substation.setCode(substationsRequestDTO.getCode());
                    substation.setName(substationsRequestDTO.getName());
                    substation.setSubProfileType(substationsRequestDTO.getSubProfileType());
                    substation.setStatus(substationsRequestDTO.getStatus());
                    substation.setCapacityKw(substationsRequestDTO.getCapacityKw());
                    substation.setCurrentLoadKw(substationsRequestDTO.getCurrentLoadKw());
                    substationRepo.save(substation);
                    return true;
                })
                .orElse(false);
    }

    // Deletes an existing substation and reports whether its ID was found.
    public boolean deleteSubstation(Long substationId) {
        return substationRepo.findById(substationId)
                .map(substation -> {
                    substationRepo.delete(substation);
                    return true;
                })
                .orElse(false);
    }

}
