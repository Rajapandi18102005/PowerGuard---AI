
package com.powerguard.dto;

import java.time.LocalDateTime;

import com.powerguard.entity.Alert;

public record AlertResponse(

        Long id,
        String labCode,
        Long readingId,
        String alertType,
        String severity,
        String message,
        Double detectedPowerW,
        Double expectedPowerW,
        String status,
        LocalDateTime createdAt

) {

    public static AlertResponse from(Alert alert) {

        return new AlertResponse(
                alert.getId(),
                alert.getLab().getLabCode(),
                alert.getReading() != null
                        ? alert.getReading().getId()
                        : null,
                alert.getAlertType(),
                alert.getSeverity(),
                alert.getMessage(),
                alert.getDetectedPowerW(),
                alert.getExpectedPowerW(),
                alert.getStatus(),
                alert.getCreatedAt()
        );
    }
}
