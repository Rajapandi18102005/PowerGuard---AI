
package com.powerguard.dto;

import java.time.LocalDateTime;

import com.powerguard.entity.Reading;

public record ReadingResponse(
        Long id,
        String labCode,
        String source,
        Double powerW,
        Double energyKwh,
        LocalDateTime recordedAt
) {
    public static ReadingResponse from(Reading reading) {
        return new ReadingResponse(
                reading.getId(),
                reading.getLab().getLabCode(),
                reading.getSource(),
                reading.getPowerW(),
                reading.getEnergyKwh(),
                reading.getRecordedAt()
        );
    }
}
