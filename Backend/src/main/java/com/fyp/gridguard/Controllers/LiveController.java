package com.fyp.gridguard.Controllers;

import com.fyp.gridguard.Models.Areas;
import com.fyp.gridguard.Models.ResidentialLoadReading;
import com.fyp.gridguard.Services.TestSimulation;

import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.net.URI;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

@RestController
@RequestMapping("/api")
@RequiredArgsConstructor
public class LiveController {

    private final TestSimulation testSimulation;

    private final RestTemplate rest = new RestTemplate();

    // Returns the ordered readings for the current local date and hour.
    @GetMapping("/live")
    public ResponseEntity<List<ResidentialLoadReading>> findByDateTime() {
        LocalDateTime currentTime = LocalDateTime.now();
        String currentDateAndHour = currentTime.format(DateTimeFormatter.ofPattern("MM-dd HH"));
        List<ResidentialLoadReading> response = testSimulation.findByDateTime(currentDateAndHour);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/demand")
    public String demand(@RequestParam(required = false) String time, @RequestParam(required = false) Double loadKw) {
        String forecastTime = time == null
                ? LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME)
                : time;
        UriComponentsBuilder request = UriComponentsBuilder
                .fromUriString("http://localhost:8000/demand")
                .queryParam("time", forecastTime);
        if (loadKw != null) {
            request.queryParam("loadKw", loadKw);
        }
        URI uri = request.build().encode().toUri();
        return rest.getForObject(uri, String.class);
    }

}