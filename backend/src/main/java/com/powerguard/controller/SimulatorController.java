package com.powerguard.controller;

import com.powerguard.service.SimulatorService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/simulator")
public class SimulatorController {
    private final SimulatorService simulatorService;
    public SimulatorController(SimulatorService simulatorService) { this.simulatorService = simulatorService; }

    @PostMapping("/start")
    public Map<String, Object> start() {
        simulatorService.start();
        return Map.of("running", true, "message", "Automatic simulation started");
    }
    @PostMapping("/stop")
    public Map<String, Object> stop() {
        simulatorService.stop();
        return Map.of("running", false, "message", "Automatic simulation stopped");
    }
    @GetMapping("/status")
    public Map<String, Object> status() {
        return Map.of("running", simulatorService.isRunning());
    }
    @PostMapping("/anomaly/{labCode}")
    public Map<String, Object> setAnomaly(@PathVariable String labCode, @RequestParam boolean enabled) {
        if (!simulatorService.setAnomaly(labCode, enabled)) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Unknown lab: " + labCode);
        }
        return Map.of("labCode", labCode, "anomalyMode", enabled,
                "message", enabled ? "High-consumption scenario enabled" : "High-consumption scenario disabled");
    }
}
