
package com.powerguard.controller;

import java.sql.Connection;
import java.util.LinkedHashMap;
import java.util.Map;

import javax.sql.DataSource;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.RestTemplate;

@RestController
@RequestMapping("/api/v1/health")
public class HealthController {

    private final DataSource dataSource;
    private final RestTemplate restTemplate;

    @Value("${AI_SERVICE_URL:http://127.0.0.1:8000}")
    private String aiServiceUrl;

    public HealthController(DataSource dataSource) {
        this.dataSource = dataSource;
        this.restTemplate = new RestTemplate();
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> checkHealth() {

        Map<String, Object> status = new LinkedHashMap<>();

        status.put("backend", "UP");

        try (Connection connection = dataSource.getConnection()) {
            status.put("database",
                    connection.isValid(2) ? "UP" : "DOWN");
        } catch (Exception e) {
            status.put("database", "DOWN");
        }

        try {
            restTemplate.getForObject(
                    aiServiceUrl + "/health",
                    Map.class
            );
            status.put("aiService", "UP");
        } catch (Exception e) {
            status.put("aiService", "DOWN");
        }

        boolean allUp =
                "UP".equals(status.get("database")) &&
                "UP".equals(status.get("aiService"));

        status.put("overall", allUp ? "UP" : "DEGRADED");

        return ResponseEntity.ok(status);
    }
}
