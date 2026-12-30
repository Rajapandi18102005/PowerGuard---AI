
package com.powerguard.service;

import java.util.List;
import java.util.Optional;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.powerguard.dto.AlertResponse;
import com.powerguard.entity.Alert;
import com.powerguard.entity.Lab;
import com.powerguard.entity.Reading;
import com.powerguard.repository.AlertRepository;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.ReadingRepository;

@Service
public class AlertService {

    private static final String AI_ALERT_TYPE = "AI_POWER_ANOMALY";

    private final AlertRepository alertRepository;
    private final LabRepository labRepository;
    private final ReadingRepository readingRepository;

    public AlertService(
            AlertRepository alertRepository,
            LabRepository labRepository,
            ReadingRepository readingRepository) {

        this.alertRepository = alertRepository;
        this.labRepository = labRepository;
        this.readingRepository = readingRepository;
    }

    // Create an alert manually through the API
    @Transactional
    public AlertResponse createAlert(
            String labCode,
            Long readingId,
            String alertType,
            String severity,
            String message,
            Double detectedPowerW,
            Double expectedPowerW) {

        Lab lab = labRepository.findByLabCode(labCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Laboratory not found: " + labCode));

        Reading reading = readingRepository.findById(readingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reading not found: " + readingId));

        if (!reading.getLab().getId().equals(lab.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Reading does not belong to the specified laboratory");
        }

        Alert alert = new Alert(
                lab,
                reading,
                alertType,
                severity,
                message,
                detectedPowerW,
                expectedPowerW
        );

        return AlertResponse.from(alertRepository.save(alert));
    }

    // Automatically create an alert when AI detects an anomaly
    @Transactional
    public Optional<AlertResponse> createAnomalyAlert(
            String labCode,
            Long readingId,
            double detectedPowerW,
            double expectedPowerW) {

        Lab lab = labRepository.findByLabCode(labCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Laboratory not found: " + labCode));

        Reading reading = readingRepository.findById(readingId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Reading not found: " + readingId));

        // Do not create duplicate OPEN AI alerts for this laboratory
        boolean alreadyOpen = alertRepository
                .existsByLab_LabCodeAndStatusAndAlertType(
                        labCode,
                        "OPEN",
                        AI_ALERT_TYPE
                );

        if (alreadyOpen) {
            return Optional.empty();
        }

        String severity = detectedPowerW >= expectedPowerW * 2
                ? "CRITICAL"
                : "HIGH";

        String message = String.format(
                "AI detected abnormal power consumption: %.2f W. Expected: %.2f W.",
                detectedPowerW,
                expectedPowerW
        );

        Alert alert = new Alert(
                lab,
                reading,
                AI_ALERT_TYPE,
                severity,
                message,
                detectedPowerW,
                expectedPowerW
        );

        Alert saved = alertRepository.save(alert);

        return Optional.of(AlertResponse.from(saved));
    }

    @Transactional
public void createPowerOverloadAlert(
        String labCode,
        Long readingId,
        double detectedPowerW,
        double thresholdW) {

    boolean alreadyOpen = alertRepository
            .existsByLab_LabCodeAndStatusAndAlertType(
                    labCode,
                    "OPEN",
                    "POWER_OVERLOAD"
            );

    if (alreadyOpen) {
        return;
    }

    Lab lab = labRepository.findByLabCode(labCode)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Lab not found: " + labCode));

    Reading reading = readingRepository.findById(readingId)
            .orElseThrow(() -> new ResponseStatusException(
                    HttpStatus.NOT_FOUND, "Reading not found: " + readingId));

    Alert alert = new Alert(
            lab,
            reading,
            "POWER_OVERLOAD",
            "CRITICAL",
            String.format(
                    "Automatic virtual power cut-off: %.2f W exceeded the maximum threshold of %.2f W.",
                    detectedPowerW,
                    thresholdW
            ),
            detectedPowerW,
            thresholdW
    );

    alertRepository.save(alert);
}

    // Acknowledge an OPEN alert
    @Transactional
    public AlertResponse acknowledgeAlert(Long alertId) {

        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alert not found: " + alertId));

        // Repeated acknowledgement is safe
        if ("ACKNOWLEDGED".equals(alert.getStatus())) {
            return AlertResponse.from(alert);
        }

        if (!"OPEN".equals(alert.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Only OPEN alerts can be acknowledged");
        }

        alert.setStatus("ACKNOWLEDGED");

        return AlertResponse.from(alertRepository.save(alert));
    }

    // Resolve an ACKNOWLEDGED alert
    @Transactional
    public AlertResponse resolveAlert(Long alertId) {

        Alert alert = alertRepository.findById(alertId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Alert not found: " + alertId));

        // Repeated resolution is safe
        if ("RESOLVED".equals(alert.getStatus())) {
            return AlertResponse.from(alert);
        }

        if (!"ACKNOWLEDGED".equals(alert.getStatus())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Alert must be ACKNOWLEDGED before resolution");
        }

        alert.setStatus("RESOLVED");

        return AlertResponse.from(alertRepository.save(alert));
    }

    // Retrieve all alerts
    @Transactional(readOnly = true)
    public List<AlertResponse> getAllAlerts() {

        return alertRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(AlertResponse::from)
                .toList();
    }

    // Retrieve alerts for a particular laboratory
    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByLab(String labCode) {

        if (!labRepository.existsByLabCode(labCode)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Laboratory not found: " + labCode);
        }

        return alertRepository
                .findTop100ByLab_LabCodeOrderByCreatedAtDesc(labCode)
                .stream()
                .map(AlertResponse::from)
                .toList();
    }

    // Retrieve alerts by status
    @Transactional(readOnly = true)
    public List<AlertResponse> getAlertsByStatus(String status) {

        return alertRepository
                .findByStatusOrderByCreatedAtDesc(status)
                .stream()
                .map(AlertResponse::from)
                .toList();
    }
}
