package com.powerguard.dto;

import com.powerguard.entity.Lab;
import java.time.LocalTime;

public record LabResponse(String labCode, String labName, String meterCode,
                          Double expectedPowerW, LocalTime operatingStart, LocalTime operatingEnd) {
    public static LabResponse from(Lab lab) {
        return new LabResponse(lab.getLabCode(), lab.getLabName(), lab.getMeterCode(),
                lab.getExpectedPowerW(), lab.getOperatingStart(), lab.getOperatingEnd());
    }
}
