package com.powerguard.service;

import com.powerguard.dto.DashboardSummary;
import com.powerguard.dto.LabDashboardItem;
import com.powerguard.repository.LabRepository;
import com.powerguard.repository.ReadingRepository;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class DashboardService {
    private final LabRepository labRepository;
    private final ReadingRepository readingRepository;

    public DashboardService(LabRepository labRepository, ReadingRepository readingRepository) {
        this.labRepository = labRepository;
        this.readingRepository = readingRepository;
    }

    public DashboardSummary summary() {
        List<LabDashboardItem> items = labRepository.findAll().stream().map(lab -> {
            var latest = readingRepository.findTopByLab_LabCodeOrderByRecordedAtDesc(lab.getLabCode());
            if (latest.isEmpty()) return new LabDashboardItem(lab.getLabCode(), lab.getLabName(),
                    0.0, lab.getExpectedPowerW(), "WAITING", null);
            var reading = latest.get();
            boolean withinHours = !reading.getRecordedAt().toLocalTime().isBefore(lab.getOperatingStart())
                    && reading.getRecordedAt().toLocalTime().isBefore(lab.getOperatingEnd());
            double limit = lab.getExpectedPowerW() * (withinHours ? 1.5 : 0.25);
            String status = reading.getPowerW() > limit ? "HIGH_USAGE" : "NORMAL";
            return new LabDashboardItem(lab.getLabCode(), lab.getLabName(), reading.getPowerW(),
                    lab.getExpectedPowerW(), status, reading.getRecordedAt());
        }).toList();
        double total = items.stream().mapToDouble(LabDashboardItem::currentPowerW).sum();
        return new DashboardSummary(total, items);
    }
}
