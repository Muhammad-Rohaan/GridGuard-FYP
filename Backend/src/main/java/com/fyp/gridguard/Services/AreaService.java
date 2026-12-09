package com.fyp.gridguard.Services;

import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Models.Areas;
import com.fyp.gridguard.Repositories.AreaRepo;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service

public class AreaService {

    @Autowired
    private AreaRepo areaRepo;


    public String registerArea(AreaDTO area) {
        try {
            if (area != null) {
                Areas newArea = new Areas(
                        area.getName(),
                        area.getCode(),
                        area.getType(),
                        area.getSubstationId(),
                        area.getCurrentLoadKw()
                );
            } else {

            }
            return null;
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }
}
