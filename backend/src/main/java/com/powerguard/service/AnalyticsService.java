
package com.powerguard.service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.powerguard.entity.Reading;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.ReadingRepository;

@Service
public class AnalyticsService {

    private static final Logger log =
            LoggerFactory.getLogger(AnalyticsService.class);

    private final LabRepository labRepository;
    private final ReadingRepository readingRepository;
    private final AlertService alertService;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String aiServiceUrl;

    public AnalyticsService(
            LabRepository labRepository,
            ReadingRepository readingRepository,
            AlertService alertService,
            ObjectMapper objectMapper,
            @Value("${app.ai-service-url}") String aiServiceUrl) {

        this.labRepository = labRepository;
        this.readingRepository = readingRepository;
        this.alertService = alertService;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
        .version(HttpClient.Version.HTTP_1_1)
        .build();

        this.aiServiceUrl = aiServiceUrl.endsWith("/")
                ? aiServiceUrl.substring(0, aiServiceUrl.length() - 1)
                : aiServiceUrl;
    }

    // Send an explicit JSON POST request to Python FastAPI
    private Map<String, Object> callAiService(
            String endpoint,
            Map<String, Object> requestBody) throws Exception {

        String jsonBody = objectMapper.writeValueAsString(requestBody);


log.info("AI request URL: {}", aiServiceUrl + endpoint);
log.info("AI JSON payload: {}", jsonBody);

        HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(aiServiceUrl + endpoint))
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .POST(HttpRequest.BodyPublishers.ofString(
                        jsonBody, StandardCharsets.UTF_8))
                .build();

        HttpResponse<String> response;

        try {
            response = httpClient.send(
                    request,
                    HttpResponse.BodyHandlers.ofString(
                            StandardCharsets.UTF_8));

        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw ex;
        }

        if (response.statusCode() < 200 ||
                response.statusCode() >= 300) {

            throw new IllegalStateException(
                    "Python AI service returned HTTP "
                            + response.statusCode()
                            + ": " + response.body());
        }

        if (response.body() == null || response.body().isBlank()) {
            throw new IllegalStateException(
                    "Python AI service returned an empty response");
        }

        return objectMapper.readValue(
                response.body(),
                new TypeReference<Map<String, Object>>() {});
    }

    // AI anomaly detection and automatic alert generation
    public Map<String, Object> anomaly(String labCode) {

        var lab = labRepository.findByLabCode(labCode)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Unknown lab"));

        var recentReadings = readingRepository
                .findTop100ByLab_LabCodeOrderByRecordedAtDesc(labCode);

        List<Double> values = new ArrayList<>(
                recentReadings.stream()
                        .map(Reading::getPowerW)
                        .toList());

        Collections.reverse(values);

        if (values.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No readings available yet");
        }

        Reading latestReading = recentReadings.get(0);

        var readingTime = latestReading.getRecordedAt().toLocalTime();

        boolean withinHours =
                !readingTime.isBefore(lab.getOperatingStart())
                && readingTime.isBefore(lab.getOperatingEnd());

        Map<String, Object> body = new LinkedHashMap<>();

        body.put("values", values);
        body.put("currentPowerW", latestReading.getPowerW());
        body.put("expectedPowerW", lab.getExpectedPowerW());
        body.put("isWithinOperatingHours", withinHours);

        try {
            Map<String, Object> aiResult =
                    callAiService("/anomaly", body);

            Object anomalyValue = aiResult.get("isAnomaly");

            boolean isAnomaly = Boolean.TRUE.equals(anomalyValue);

            boolean alertCreated = false;

            if (isAnomaly) {
                alertService.createAnomalyAlert(
                        labCode,
                        latestReading.getId(),
                        latestReading.getPowerW(),
                        lab.getExpectedPowerW());

                alertCreated = true;
            }

            Map<String, Object> response =
                    new LinkedHashMap<>(aiResult);

            response.put("labCode", labCode);
            response.put("readingId", latestReading.getId());
            response.put("alertCreated", alertCreated);

            return response;

        } catch (ResponseStatusException ex) {
            throw ex;

        } catch (Exception ex) {

            log.error(
                    "AI anomaly detection failed for lab {}",
                    labCode,
                    ex);

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI anomaly detection failed: " + ex.getMessage(),
                    ex);
        }
    }

    // AI energy forecasting
    public Map<String, Object> forecast(String labCode) {

        if (!labRepository.existsByLabCode(labCode)) {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Unknown lab");
        }

        List<Double> values = new ArrayList<>(
                readingRepository
                        .findTop100ByLab_LabCodeOrderByRecordedAtDesc(labCode)
                        .stream()
                        .map(Reading::getPowerW)
                        .toList());

        Collections.reverse(values);

        if (values.isEmpty()) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "No readings available yet");
        }

        Map<String, Object> body = Map.of(
                "values", values,
                "intervalMinutes", 15,
                "steps", 4);

        try {
            return callAiService("/forecast", body);

        } catch (Exception ex) {

            log.error(
                    "AI forecasting failed for lab {}",
                    labCode,
                    ex);

            throw new ResponseStatusException(
                    HttpStatus.SERVICE_UNAVAILABLE,
                    "AI forecasting failed: " + ex.getMessage(),
                    ex);
        }
    }
}
