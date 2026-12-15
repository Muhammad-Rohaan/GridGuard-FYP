package com.fyp.gridguard.Services;

import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Models.Areas;
import com.fyp.gridguard.Models.Substation;
import com.fyp.gridguard.Repositories.AreaRepo;
import com.fyp.gridguard.Repositories.SubstationRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.Optional;

@Service

public class AreaService {

    @Autowired
    private AreaRepo areaRepo;
    @Autowired
    private SubstationRepo substationRepo;


    public String registerArea(AreaDTO area) {
        try {
            Optional<Substation> existingSub = substationRepo.findById(area.getSubstationId());
            if (existingSub == null) {
                throw new RuntimeException("No substation to map with. ");
            }

            if (area == null) {
                return "Area details are required.";
            } else {
                Areas newArea = new Areas(
                        area.getName(),
                        area.getCode(),
                        area.getType(),
                        existingSub,
                        area.getCurrentLoadKw()
                );
                areaRepo.save(newArea);
                return "Area Registered Successfully";
            }

        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    public List<Areas> fetchAllAreas() {
        return areaRepo.findAll();
    }

    public boolean updateArea(Long areaId, AreaDTO areaDTO) {
        Optional<Areas> existingArea = areaRepo.findById(areaId);
        if (existingArea.isEmpty()) {
            return false;
        }

        Optional<Substation> existingSubstation = substationRepo.findById(areaDTO.getSubstationId());
        if (existingSubstation.isEmpty()) {
            throw new IllegalArgumentException("No substation to map with.");
        }

        Areas area = existingArea.get();
        area.setName(areaDTO.getName());
        area.setCode(areaDTO.getCode());
        area.setType(areaDTO.getType());
        area.setSubstation(existingSubstation.get());
        area.setCurrentLoadKw(areaDTO.getCurrentLoadKw());
        area.setUpdatedAt(areaDTO.getUpdatedAt());
        areaRepo.save(area);
        return true;
    }

    public boolean deleteArea(Long areaId) {
        Optional<Areas> existingArea = areaRepo.findById(areaId);
        if (existingArea.isEmpty()) {
            return false;
        }

        areaRepo.delete(existingArea.get());
        return true;
    }
}
