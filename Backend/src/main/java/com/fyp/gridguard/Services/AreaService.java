package com.fyp.gridguard.Services;

import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Models.Areas;
import com.fyp.gridguard.Models.Substation;
import com.fyp.gridguard.Repositories.AreaRepo;
import com.fyp.gridguard.Repositories.SubstationRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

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

            if (area != null) {
                Areas newArea = new Areas(
                        area.getName(),
                        area.getCode(),
                        area.getType(),
                        existingSub,
                        area.getCurrentLoadKw()
                );
                areaRepo.save(newArea);
                return "Area Registered Successfully";

            } else {
                return "Area details are required.";
            }
            
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
