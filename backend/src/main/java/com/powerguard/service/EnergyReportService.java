
package com.powerguard.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.powerguard.dto.EnergyReportResponse;
import com.powerguard.entity.Lab;
import com.powerguard.entity.Reading;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.ReadingRepository;

@Service
public class EnergyReportService {

    private final ReadingRepository readingRepository;
    private final LabRepository labRepository;

    public EnergyReportService(
            ReadingRepository readingRepository,
            LabRepository labRepository) {
        this.readingRepository = readingRepository;
        this.labRepository = labRepository;
    }

    public EnergyReportResponse generateReport(
            LocalDate fromDate,
            LocalDate toDate) {

        if (fromDate == null || toDate == null || toDate.isBefore(fromDate)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Invalid report date range"
            );
        }

        LocalDateTime start = fromDate.atStartOfDay();
        LocalDateTime end = toDate.plusDays(1).atStartOfDay();

        List<Reading> readings =
                readingRepository
                        .findByRecordedAtGreaterThanEqualAndRecordedAtLessThanOrderByRecordedAtAsc(
                                start, end
                        );

        // Calculate overall energy consumption.
        double totalEnergy = readings.stream()
                .map(Reading::getEnergyKwh)
                .filter(value -> value != null)
                .mapToDouble(Double::doubleValue)
                .sum();

        // Find peak power reading.
        Reading peakReading = readings.stream()
                .max(Comparator.comparing(Reading::getPowerW))
                .orElse(null);

        double peakPower = peakReading == null
                ? 0.0
                : peakReading.getPowerW();

        LocalDateTime peakTime = peakReading == null
                ? null
                : peakReading.getRecordedAt();

        // Calculate daily energy consumption.
        Map<LocalDate, Double> dailyEnergyMap = new LinkedHashMap<>();
        Map<LocalDate, Long> dailyCountMap = new LinkedHashMap<>();

        for (LocalDate date = fromDate;
             !date.isAfter(toDate);
             date = date.plusDays(1)) {

            dailyEnergyMap.put(date, 0.0);
            dailyCountMap.put(date, 0L);
        }

        for (Reading reading : readings) {

            LocalDate date = reading.getRecordedAt().toLocalDate();

            dailyEnergyMap.merge(
                    date,
                    reading.getEnergyKwh() == null
                            ? 0.0
                            : reading.getEnergyKwh(),
                    Double::sum
            );

            dailyCountMap.merge(date, 1L, Long::sum);
        }

        List<EnergyReportResponse.DailyEnergy> dailyReports =
                new ArrayList<>();

        dailyEnergyMap.forEach((date, energy) ->
                dailyReports.add(
                        new EnergyReportResponse.DailyEnergy(
                                date,
                                energy,
                                dailyCountMap.get(date)
                        )
                )
        );

        // Calculate laboratory-wise consumption.
        Map<String, List<Reading>> labReadings = new LinkedHashMap<>();

        for (Lab lab : labRepository.findAll()) {
            labReadings.put(lab.getLabCode(), new ArrayList<>());
        }

        for (Reading reading : readings) {
            labReadings.computeIfAbsent(
                    reading.getLab().getLabCode(),
                    key -> new ArrayList<>()
            ).add(reading);
        }

        List<EnergyReportResponse.LabEnergy> labReports =
                new ArrayList<>();

        Map<String, String> labNames = new LinkedHashMap<>();

        for (Lab lab : labRepository.findAll()) {
            labNames.put(lab.getLabCode(), lab.getLabName());
        }

        labReadings.forEach((labCode, labRecords) -> {

            double labEnergy = labRecords.stream()
                    .map(Reading::getEnergyKwh)
                    .filter(value -> value != null)
                    .mapToDouble(Double::doubleValue)
                    .sum();

            double labPeak = labRecords.stream()
                    .mapToDouble(Reading::getPowerW)
                    .max()
                    .orElse(0.0);

            labReports.add(
                    new EnergyReportResponse.LabEnergy(
                            labCode,
                            labNames.getOrDefault(labCode, labCode),
                            labEnergy,
                            labPeak,
                            labRecords.size()
                    )
            );
        });

        return new EnergyReportResponse(
                fromDate,
                toDate,
                totalEnergy,
                peakPower,
                peakTime,
                readings.size(),
                dailyReports,
                labReports
        );
    }
}
