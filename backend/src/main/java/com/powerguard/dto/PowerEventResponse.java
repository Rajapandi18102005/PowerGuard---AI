package com.powerguard.dto;

import java.time.LocalDateTime;

import com.powerguard.entity.PowerEvent;

public record PowerEventResponse(
        Long id,
        String labCode,
        String eventType,
        Double powerW,
        Double thresholdW,
        String description,
        LocalDateTime createdAt
) {
    public static PowerEventResponse from(PowerEvent event) {
        return new PowerEventResponse(
                event.getId(),
                event.getLab().getLabCode(),
                event.getEventType(),
                event.getPowerW(),
                event.getThresholdW(),
                event.getDescription(),
                event.getCreatedAt()
        );
    }
}