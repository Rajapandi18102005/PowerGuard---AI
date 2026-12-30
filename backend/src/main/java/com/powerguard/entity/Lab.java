package com.powerguard.entity;

import jakarta.persistence.*;
import java.time.LocalTime;

@Entity
@Table(name = "labs")
public class Lab {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "lab_code", nullable = false, unique = true, length = 30)
    private String labCode;
    @Column(name = "lab_name", nullable = false, length = 100)
    private String labName;
    @Column(name = "meter_code", nullable = false, unique = true, length = 30)
    private String meterCode;
    @Column(name = "expected_power_w", nullable = false)
    private Double expectedPowerW;
    @Column(name = "operating_start", nullable = false)
    private LocalTime operatingStart;
    @Column(name = "operating_end", nullable = false)
    private LocalTime operatingEnd;
    @Column(nullable = false)
    private Boolean enabled = true;

    protected Lab() {}

    public Lab(String labCode, String labName, String meterCode, Double expectedPowerW,
               LocalTime operatingStart, LocalTime operatingEnd) {
        this.labCode = labCode;
        this.labName = labName;
        this.meterCode = meterCode;
        this.expectedPowerW = expectedPowerW;
        this.operatingStart = operatingStart;
        this.operatingEnd = operatingEnd;
        this.enabled = true;
    }

    public Long getId() { return id; }
    public String getLabCode() { return labCode; }
    public String getLabName() { return labName; }
    public String getMeterCode() { return meterCode; }
    public Double getExpectedPowerW() { return expectedPowerW; }
    public LocalTime getOperatingStart() { return operatingStart; }
    public LocalTime getOperatingEnd() { return operatingEnd; }
    public Boolean getEnabled() { return enabled; }
}
