package com.powerguard.service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.powerguard.dto.PowerControlResponse;
import com.powerguard.dto.PowerEventResponse;
import com.powerguard.entity.Lab;
import com.powerguard.entity.PowerEvent;
import com.powerguard.entity.VirtualPowerControl;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.PowerEventRepository;
import com.powerguard.repository.VirtualPowerControlRepository;

@Service
public class PowerControlService {

    private static final double RECOVERY_RATIO = 0.95;
    private static final int REQUIRED_SAFE_READINGS = 3;

    private final LabRepository labRepository;
    private final VirtualPowerControlRepository controlRepository;
    private final PowerEventRepository eventRepository;
    private final AlertService alertService;

    private final ConcurrentHashMap<String, AtomicInteger> safeReadingCounts =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, Double> latestPowerValues =
            new ConcurrentHashMap<>();

    private final ConcurrentHashMap<String, String> readingTypes =
            new ConcurrentHashMap<>();

    public PowerControlService(
            LabRepository labRepository,
            VirtualPowerControlRepository controlRepository,
            PowerEventRepository eventRepository,
            AlertService alertService) {

        this.labRepository = labRepository;
        this.controlRepository = controlRepository;
        this.eventRepository = eventRepository;
        this.alertService = alertService;
    }

    private VirtualPowerControl getOrCreate(String labCode) {

        Lab lab = labRepository.findByLabCode(labCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Lab not found: " + labCode));

        return controlRepository.findByLab_LabCode(labCode)
                .orElseGet(() -> controlRepository.save(
                        new VirtualPowerControl(
                                lab,
                                lab.getExpectedPowerW() * 1.20
                        )
                ));
    }

    private void saveEvent(
            VirtualPowerControl control,
            String eventType,
            Double powerW,
            Double thresholdW,
            String description) {

        eventRepository.save(new PowerEvent(
                control.getLab(),
                eventType,
                powerW,
                thresholdW,
                description
        ));
    }

    private PowerControlResponse buildResponse(
            VirtualPowerControl control) {

        String labCode = control.getLab().getLabCode();

        AtomicInteger counter = safeReadingCounts.get(labCode);

        int recoveryCount = counter == null
                ? 0
                : Math.min(counter.get(), REQUIRED_SAFE_READINGS);

        return PowerControlResponse.from(
                control,
                latestPowerValues.get(labCode),
                readingTypes.getOrDefault(labCode, "WAITING_FOR_READING"),
                recoveryCount,
                REQUIRED_SAFE_READINGS,
                control.getMaxPowerW() * RECOVERY_RATIO
        );
    }

    @Transactional
    public List<PowerControlResponse> getAllStatuses() {

        return labRepository.findAll()
                .stream()
                .map(lab -> buildResponse(
                        getOrCreate(lab.getLabCode())))
                .toList();
    }

    @Transactional
    public PowerControlResponse getStatus(String labCode) {

        return buildResponse(getOrCreate(labCode));
    }

    @Transactional(readOnly = true)
    public List<PowerEventResponse> getEvents(String labCode) {

        List<PowerEvent> events;

        if (labCode == null || labCode.isBlank()) {
            events = eventRepository
                    .findTop100ByOrderByCreatedAtDesc();
        } else {
            events = eventRepository
                    .findTop100ByLab_LabCodeOrderByCreatedAtDesc(
                            labCode);
        }

        return events.stream()
                .map(PowerEventResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public boolean isPowerOn(String labCode) {

        return controlRepository.findByLab_LabCode(labCode)
                .map(control -> Boolean.TRUE.equals(
                        control.getVirtualPowerOn()))
                .orElse(true);
    }

    @Transactional
    public void evaluateReading(
            String labCode,
            double powerW,
            Long readingId) {

        VirtualPowerControl control = getOrCreate(labCode);

        latestPowerValues.put(labCode, powerW);

        // Power OFF: this value represents estimated demand.
        if (!Boolean.TRUE.equals(control.getVirtualPowerOn())) {

            readingTypes.put(labCode, "ESTIMATED_DEMAND");

            double recoveryThreshold =
                    control.getMaxPowerW() * RECOVERY_RATIO;

            if (powerW <= recoveryThreshold) {

                AtomicInteger counter = safeReadingCounts
                        .computeIfAbsent(
                                labCode,
                                key -> new AtomicInteger(0));

                int safeCount = counter.incrementAndGet();

                if (safeCount >= REQUIRED_SAFE_READINGS) {

                    control.setVirtualPowerOn(true);
                    controlRepository.save(control);

                    saveEvent(
                            control,
                            "AUTO_RESTORED",
                            powerW,
                            control.getMaxPowerW(),
                            "Power automatically restored after "
                                    + safeCount
                                    + " consecutive safe readings."
                    );

                    System.out.println(
                            "AUTOMATIC POWER RESTORED for "
                                    + labCode);
                }

            } else {

                safeReadingCounts.computeIfAbsent(
                        labCode,
                        key -> new AtomicInteger(0))
                        .set(0);
            }

            return;
        }

        // Power ON: this is the latest simulated reading.
        readingTypes.put(labCode, "SIMULATED_READING");

        if (powerW > control.getMaxPowerW()) {

            control.setVirtualPowerOn(false);
            control.setCutoffAt(LocalDateTime.now());

            controlRepository.save(control);

            safeReadingCounts.remove(labCode);

            saveEvent(
                    control,
                    "AUTO_CUTOFF",
                    powerW,
                    control.getMaxPowerW(),
                    "Automatic cut-off: detected power usage "
                            + powerW
                            + " W exceeded threshold "
                            + control.getMaxPowerW()
                            + " W."
            );

            alertService.createPowerOverloadAlert(
                    labCode,
                    readingId,
                    powerW,
                    control.getMaxPowerW()
            );
        }
    }

    @Transactional
    public PowerControlResponse restore(String labCode) {

        VirtualPowerControl control = getOrCreate(labCode);

        boolean wasOff =
                !Boolean.TRUE.equals(control.getVirtualPowerOn());

        control.setVirtualPowerOn(true);

        safeReadingCounts.remove(labCode);

        controlRepository.save(control);

        if (wasOff) {
            saveEvent(
                    control,
                    "MANUAL_RESTORED",
                    latestPowerValues.get(labCode),
                    control.getMaxPowerW(),
                    "Power manually restored."
            );
        }

        return buildResponse(control);
    }

    @Transactional
    public PowerControlResponse cutOff(String labCode) {

        VirtualPowerControl control = getOrCreate(labCode);

        boolean wasOn =
                Boolean.TRUE.equals(control.getVirtualPowerOn());

        control.setVirtualPowerOn(false);
        control.setCutoffAt(LocalDateTime.now());

        safeReadingCounts.remove(labCode);

        controlRepository.save(control);

        if (wasOn) {
            saveEvent(
                    control,
                    "MANUAL_CUTOFF",
                    latestPowerValues.get(labCode),
                    control.getMaxPowerW(),
                    "Power manually cut off."
            );
        }

        return buildResponse(control);
    }

    @Transactional
    public PowerControlResponse updateThreshold(
            String labCode,
            double maxPowerW) {

        if (!Double.isFinite(maxPowerW) || maxPowerW <= 0) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Threshold must be greater than zero");
        }

        VirtualPowerControl control = getOrCreate(labCode);

        double oldThreshold = control.getMaxPowerW();

        control.setMaxPowerW(maxPowerW);

        safeReadingCounts.remove(labCode);

        controlRepository.save(control);

        saveEvent(
                control,
                "THRESHOLD_UPDATED",
                latestPowerValues.get(labCode),
                maxPowerW,
                "Power threshold changed from "
                        + oldThreshold
                        + " W to "
                        + maxPowerW
                        + " W."
        );

        return buildResponse(control);
    }
}