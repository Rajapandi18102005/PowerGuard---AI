
package com.powerguard.controller;

import java.util.List;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.powerguard.dto.AlertResponse;
import com.powerguard.service.AlertService;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.PositiveOrZero;

@RestController
@RequestMapping("/api/v1/alerts")
public class AlertController {

    private final AlertService alertService;

    public AlertController(AlertService alertService) {
        this.alertService = alertService;
    }

    // Create an alert
    @PostMapping
    public AlertResponse createAlert(@Valid @RequestBody AlertRequest request) {
        return alertService.createAlert(
                request.labCode(),
                request.readingId(),
                request.alertType(),
                request.severity(),
                request.message(),
                request.detectedPowerW(),
                request.expectedPowerW()
        );
    }
    // Acknowledge an alert
@PutMapping("/{alertId}/acknowledge")
public AlertResponse acknowledgeAlert(
        @PathVariable Long alertId) {

    return alertService.acknowledgeAlert(alertId);
}

// Resolve an acknowledged alert
@PutMapping("/{alertId}/resolve")
public AlertResponse resolveAlert(
        @PathVariable Long alertId) {

    return alertService.resolveAlert(alertId);
}

    // Get all alerts
    @GetMapping
    public List<AlertResponse> getAllAlerts() {
        return alertService.getAllAlerts();
    }

    // Get alerts for a laboratory
    @GetMapping("/lab/{labCode}")
    public List<AlertResponse> getAlertsByLab(@PathVariable String labCode) {
        return alertService.getAlertsByLab(labCode);
    }

    // Get alerts by status
    @GetMapping("/status/{status}")
    public List<AlertResponse> getAlertsByStatus(@PathVariable String status) {
        return alertService.getAlertsByStatus(status.toUpperCase());
    }

    public record AlertRequest(
            @NotBlank String labCode,
            @NotNull @Positive Long readingId,
            @NotBlank String alertType,
            @NotBlank String severity,
            @NotBlank String message,
            @NotNull @PositiveOrZero Double detectedPowerW,
            @NotNull @PositiveOrZero Double expectedPowerW
    ) {}
}
