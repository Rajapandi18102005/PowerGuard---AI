package com.powerguard.controller;

import com.powerguard.service.AnalyticsService;
import org.springframework.web.bind.annotation.*;
import java.util.Map;

@RestController
@RequestMapping("/api/v1/analytics")
public class AnalyticsController {
    private final AnalyticsService analyticsService;
    public AnalyticsController(AnalyticsService analyticsService) { this.analyticsService = analyticsService; }
    @GetMapping("/{labCode}/anomaly")
    public Map<String, Object> anomaly(@PathVariable String labCode) {
        return analyticsService.anomaly(labCode);
    }
    @GetMapping("/{labCode}/forecast")
    public Map<String, Object> forecast(@PathVariable String labCode) {
        return analyticsService.forecast(labCode);
    }
}
