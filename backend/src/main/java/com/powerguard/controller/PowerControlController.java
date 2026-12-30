package com.powerguard.controller;

import java.util.List;

import org.springframework.web.bind.annotation.*;

import com.powerguard.dto.PowerControlResponse;
import com.powerguard.dto.PowerEventResponse;
import com.powerguard.service.PowerControlService;

@RestController
@RequestMapping("/api/v1/power-control")
public class PowerControlController {

    private final PowerControlService powerControlService;

    public PowerControlController(
            PowerControlService powerControlService) {
        this.powerControlService = powerControlService;
    }

    @GetMapping("/status")
    public List<PowerControlResponse> getAllStatuses() {
        return powerControlService.getAllStatuses();
    }

    @GetMapping("/events")
    public List<PowerEventResponse> getEvents(
            @RequestParam(required = false) String labCode) {
        return powerControlService.getEvents(labCode);
    }

    @GetMapping("/{labCode}")
    public PowerControlResponse getStatus(
            @PathVariable String labCode) {
        return powerControlService.getStatus(labCode);
    }

    @PostMapping("/{labCode}/cutoff")
    public PowerControlResponse cutOff(
            @PathVariable String labCode) {
        return powerControlService.cutOff(labCode);
    }

    @PostMapping("/{labCode}/restore")
    public PowerControlResponse restore(
            @PathVariable String labCode) {
        return powerControlService.restore(labCode);
    }

    @PutMapping("/{labCode}/threshold")
    public PowerControlResponse updateThreshold(
            @PathVariable String labCode,
            @RequestParam double maxPowerW) {
        return powerControlService.updateThreshold(labCode, maxPowerW);
    }
}