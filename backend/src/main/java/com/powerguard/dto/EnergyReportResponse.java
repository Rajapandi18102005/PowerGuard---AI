
package com.powerguard.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

public record EnergyReportResponse(
        LocalDate fromDate,
        LocalDate toDate,
        double totalEnergyKwh,
        double peakPowerW,
        LocalDateTime peakRecordedAt,
        long totalReadings,
        List<DailyEnergy> dailyEnergy,
        List<LabEnergy> laboratoryComparison
) {

    public record DailyEnergy(
            LocalDate date,
            double energyKwh,
            long readingCount
    ) {}

    public record LabEnergy(
            String labCode,
            String labName,
            double energyKwh,
            double peakPowerW,
            long readingCount
    ) {}
}
