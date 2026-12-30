package com.powerguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "virtual_power_controls")
public class VirtualPowerControl {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(fetch = FetchType.EAGER, optional = false)
    @JoinColumn(name = "lab_id", nullable = false, unique = true)
    private Lab lab;

    @Column(name = "max_power_w", nullable = false)
    private Double maxPowerW;

    @Column(name = "virtual_power_on", nullable = false)
    private Boolean virtualPowerOn = true;

    @Column(name = "cutoff_at")
    private LocalDateTime cutoffAt;

    @Column(name = "updated_at", nullable = false)
    private LocalDateTime updatedAt = LocalDateTime.now();

    protected VirtualPowerControl() {}

    public VirtualPowerControl(Lab lab, Double maxPowerW) {
        this.lab = lab;
        this.maxPowerW = maxPowerW;
        this.virtualPowerOn = true;
        this.updatedAt = LocalDateTime.now();
    }

    public Long getId() { return id; }
    public Lab getLab() { return lab; }
    public Double getMaxPowerW() { return maxPowerW; }
    public Boolean getVirtualPowerOn() { return virtualPowerOn; }
    public LocalDateTime getCutoffAt() { return cutoffAt; }
    public LocalDateTime getUpdatedAt() { return updatedAt; }

    public void setMaxPowerW(Double maxPowerW) {
        this.maxPowerW = maxPowerW;
        this.updatedAt = LocalDateTime.now();
    }

    public void setVirtualPowerOn(Boolean virtualPowerOn) {
        this.virtualPowerOn = virtualPowerOn;
        this.updatedAt = LocalDateTime.now();
    }

    public void setCutoffAt(LocalDateTime cutoffAt) {
        this.cutoffAt = cutoffAt;
        this.updatedAt = LocalDateTime.now();
    }
}