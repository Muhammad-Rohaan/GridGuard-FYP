package com.fyp.gridguard.Controllers;


import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Routes.AreaRoutes;
import com.fyp.gridguard.Services.AreaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("api/admin/areas")
public class AreaController extends AreaRoutes {

    @Autowired
    AreaService areaService;

    @Override
    @PostMapping("/register-area")
    public ResponseEntity<String> addArea(AreaDTO area) {
        try {
            String response = areaService.registerArea(area);
            return ResponseEntity.status(201).body(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error in Registering Area: "+e);
        }
    }










}
