package com.powerguard.dto;

import java.time.LocalDateTime;

public record LabDashboardItem(String labCode, String labName, Double currentPowerW,
                                Double expectedPowerW, String status, LocalDateTime recordedAt) {}
