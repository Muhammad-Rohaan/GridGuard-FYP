package com.fyp.gridguard.Controllers;


import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Models.Areas;
import com.fyp.gridguard.Routes.AreaRoutes;
import com.fyp.gridguard.Services.AreaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("api/admin/areas")
public class AreaController extends AreaRoutes {

    @Autowired
    AreaService areaService;

    @Override
    @PostMapping("/register-area")
    public ResponseEntity<String> addArea(@RequestBody AreaDTO area) {
        try {
            String response = areaService.registerArea(area);
            return ResponseEntity.status(201).body(response);
        } catch (Exception e) {
            return ResponseEntity.status(500).body("Error in Registering Area: " + e);
        }
    }

    @Override
    @GetMapping("/fetch-areas")
    public ResponseEntity<List<Areas>> fetchAllAreas() {
        try {
            List<Areas> areas = areaService.fetchAllAreas();
            return ResponseEntity.ok(areas);
        } catch (Exception e) {
            throw new RuntimeException(e);
        }
    }

    @Override
    @PutMapping("/update-area/{areaId}")
    public ResponseEntity<String> updateArea(
            @PathVariable Long areaId,
            @RequestBody AreaDTO area) {
        if (area == null) {
            return ResponseEntity.badRequest().body("Area data is required.");
        }

        try {
            if (!areaService.updateArea(areaId, area)) {
                return ResponseEntity.notFound().build();
            }
            return ResponseEntity.ok("Area Updated");
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(e.getMessage());
        }
    }

    @Override
    @DeleteMapping("/delete-area/{areaId}")
    public ResponseEntity<String> deleteArea(@PathVariable Long areaId) {
        if (!areaService.deleteArea(areaId)) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok("Area Deleted");
    }
}
