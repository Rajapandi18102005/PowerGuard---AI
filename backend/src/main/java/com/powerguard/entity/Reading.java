package com.powerguard.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "readings", indexes = @Index(name = "idx_readings_lab_time", columnList = "lab_id, recorded_at"))
public class Reading {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @ManyToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "lab_id", nullable = false)
    private Lab lab;
    @Column(nullable = false, length = 20)
    private String source;
    @Column(name = "power_w", nullable = false)
    private Double powerW;
    @Column(name = "energy_kwh")
    private Double energyKwh;
    @Column(name = "recorded_at", nullable = false)
    private LocalDateTime recordedAt;

    protected Reading() {}

    public Reading(Lab lab, String source, Double powerW, Double energyKwh, LocalDateTime recordedAt) {
        this.lab = lab;
        this.source = source;
        this.powerW = powerW;
        this.energyKwh = energyKwh;
        this.recordedAt = recordedAt;
    }

    public Long getId() { return id; }
    public Lab getLab() { return lab; }
    public String getSource() { return source; }
    public Double getPowerW() { return powerW; }
    public Double getEnergyKwh() { return energyKwh; }
    public LocalDateTime getRecordedAt() { return recordedAt; }
}
