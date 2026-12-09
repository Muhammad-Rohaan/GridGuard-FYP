package com.fyp.gridguard.Routes;

import com.fyp.gridguard.DTOs.AreaDTO;
import com.fyp.gridguard.Models.Areas;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;

public abstract class AreaRoutes {
    /// POST
    public abstract ResponseEntity<String> addArea(@RequestBody AreaDTO area);
}
