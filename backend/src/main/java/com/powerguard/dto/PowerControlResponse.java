package com.powerguard.dto;

import java.time.LocalDateTime;

import com.powerguard.entity.VirtualPowerControl;

public record PowerControlResponse(
        String labCode,
        Double maxPowerW,
        Boolean virtualPowerOn,
        LocalDateTime cutoffAt,
        LocalDateTime updatedAt,
        Double latestPowerW,
        String powerReadingType,
        Integer recoverySafeReadings,
        Integer requiredSafeReadings,
        Double recoveryThresholdW
) {

    public static PowerControlResponse from(
            VirtualPowerControl control,
            Double latestPowerW,
            String powerReadingType,
            Integer recoverySafeReadings,
            Integer requiredSafeReadings,
            Double recoveryThresholdW) {

        return new PowerControlResponse(
                control.getLab().getLabCode(),
                control.getMaxPowerW(),
                control.getVirtualPowerOn(),
                control.getCutoffAt(),
                control.getUpdatedAt(),
                latestPowerW,
                powerReadingType,
                recoverySafeReadings,
                requiredSafeReadings,
                recoveryThresholdW
        );
    }
}