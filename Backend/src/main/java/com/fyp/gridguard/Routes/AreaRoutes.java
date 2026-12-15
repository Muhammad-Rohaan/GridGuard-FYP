package com.fyp.gridguard.Routes;

import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Models.Areas;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

import java.util.List;

public abstract class AreaRoutes {
    public abstract ResponseEntity<String> addArea(@RequestBody AreaDTO area);
    public abstract ResponseEntity<List<Areas>> fetchAllAreas();
    public abstract ResponseEntity<String> updateArea(
            @PathVariable Long areaId,
            @RequestBody AreaDTO area);
    public abstract ResponseEntity<String> deleteArea(@PathVariable Long areaId);
}
