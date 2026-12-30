
package com.powerguard.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.powerguard.dto.EnergyReportResponse;
import com.powerguard.service.EnergyReportService;

@RestController
@RequestMapping("/api/v1/reports")
public class EnergyReportController {

    private final EnergyReportService energyReportService;

    public EnergyReportController(
            EnergyReportService energyReportService) {
        this.energyReportService = energyReportService;
    }

    @GetMapping("/energy")
    public EnergyReportResponse getEnergyReport(
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate fromDate,

            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate toDate) {

        return energyReportService.generateReport(
                fromDate,
                toDate
        );
    }
}
