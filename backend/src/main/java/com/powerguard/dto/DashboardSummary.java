package com.powerguard.dto;
import java.util.List;
public record DashboardSummary(Double totalPowerW, List<LabDashboardItem> labs) {}
