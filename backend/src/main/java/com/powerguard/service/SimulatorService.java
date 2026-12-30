
package com.powerguard.service;

import java.time.LocalDateTime;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.concurrent.atomic.AtomicBoolean;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import com.powerguard.dto.ReadingResponse;
import com.powerguard.entity.Lab;
import com.powerguard.repository.LabRepository;

@Service
public class SimulatorService {

    private final LabRepository labRepository;
    private final ReadingService readingService;
    private final PowerControlService powerControlService;

    private final AtomicBoolean running;
    private final Set<String> anomalyLabs =
            ConcurrentHashMap.newKeySet();

    private final int intervalMinutes;

    public SimulatorService(
            LabRepository labRepository,
            ReadingService readingService,
            PowerControlService powerControlService,
            @Value("${app.simulator.enabled-on-startup:true}") boolean enabled,
            @Value("${app.simulator.simulated-interval-minutes:15}") int intervalMinutes) {

        this.labRepository = labRepository;
        this.readingService = readingService;
        this.powerControlService = powerControlService;
        this.running = new AtomicBoolean(enabled);
        this.intervalMinutes = intervalMinutes;
    }

    @Scheduled(fixedDelayString = "${app.simulator.interval-ms:10000}")
    public void generateReadings() {

        if (!running.get()) return;

        LocalDateTime timestamp = LocalDateTime.now();

        for (Lab lab : labRepository.findAll()) {

            if (!Boolean.TRUE.equals(lab.getEnabled())) continue;

            double baseline = lab.getExpectedPowerW();

            boolean withinHours =
                    !timestamp.toLocalTime().isBefore(lab.getOperatingStart())
                    && timestamp.toLocalTime().isBefore(lab.getOperatingEnd());

            double normalLevel = withinHours
                    ? baseline
                    : baseline * 0.15;

            double variation =
                    ThreadLocalRandom.current().nextDouble(-0.04, 0.04);

            double power = normalLevel * (1 + variation);

            if (anomalyLabs.contains(lab.getLabCode())) {
                power = baseline * 2.4;
            }

            // Check whether virtual electricity supply is ON.
            boolean powerOn =
                    powerControlService.isPowerOn(lab.getLabCode());

            if (powerOn) {

                // Save actual simulated consumption only while power is ON.
                double energy = power / 1000.0
                        * (intervalMinutes / 60.0);

                ReadingResponse reading = readingService.record(
                        lab.getLabCode(),
                        "SIMULATED",
                        power,
                        energy,
                        timestamp
                );

                // Detect overload.
                powerControlService.evaluateReading(
                        lab.getLabCode(),
                        power,
                        reading.id()
                );

            } else {

                // Power is OFF: check estimated demand for safe recovery.
                // Do not record this as actual energy consumption.
                powerControlService.evaluateReading(
                        lab.getLabCode(),
                        power,
                        null
                );
            }
        }
    }

    public boolean start() {
        running.set(true);
        return true;
    }

    public boolean stop() {
        running.set(false);
        return true;
    }

    public boolean isRunning() {
        return running.get();
    }

    public boolean setAnomaly(String labCode, boolean enabled) {

        if (!labRepository.existsByLabCode(labCode)) {
            return false;
        }

        if (enabled) {
            anomalyLabs.add(labCode);
        } else {
            anomalyLabs.remove(labCode);
        }

        return true;
    }

    public boolean anomalyEnabled(String labCode) {
        return anomalyLabs.contains(labCode);
    }
}
