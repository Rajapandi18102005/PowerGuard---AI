
package com.powerguard.service;

import java.time.LocalDateTime;
import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.powerguard.dto.ManualReadingRequest;
import com.powerguard.dto.ReadingResponse;
import com.powerguard.entity.Lab;
import com.powerguard.entity.Reading;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.ReadingRepository;

@Service
public class ReadingService {

    private final LabRepository labRepository;
    private final ReadingRepository readingRepository;

    public ReadingService(
            LabRepository labRepository,
            ReadingRepository readingRepository) {
        this.labRepository = labRepository;
        this.readingRepository = readingRepository;
    }

    public ReadingResponse record(
            String labCode,
            String source,
            double powerW,
            Double energyKwh,
            LocalDateTime recordedAt) {

        if (!Double.isFinite(powerW) || powerW < 0 || powerW > 1_000_000) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "powerW must be between 0 and 1,000,000");
        }

        Lab lab = labRepository.findByLabCode(labCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Unknown lab: " + labCode));

        // Calculate energy for a 15-minute interval
        double calculatedEnergy = powerW * 15 / 60.0 / 1000.0;

        LocalDateTime timestamp =
                recordedAt == null ? LocalDateTime.now() : recordedAt;

        Reading saved = readingRepository.save(
                new Reading(
                        lab,
                        source,
                        powerW,
                        calculatedEnergy,
                        timestamp
                )
        );

        return ReadingResponse.from(saved);
    }

    public ReadingResponse recordManual(ManualReadingRequest request) {
        return record(
                request.labCode(),
                "MANUAL",
                request.powerW(),
                null,
                request.recordedAt()
        );
    }

    public List<ReadingResponse> recent(String labCode) {
        if (!labRepository.existsByLabCode(labCode)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Unknown lab: " + labCode);
        }

        return readingRepository
                .findTop100ByLab_LabCodeOrderByRecordedAtDesc(labCode)
                .stream()
                .map(ReadingResponse::from)
                .toList();
    }
}
