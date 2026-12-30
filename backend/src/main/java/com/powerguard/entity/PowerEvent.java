package com.powerguard.entity;

import java.time.LocalDateTime;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "power_events")
public class PowerEvent {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lab_id", nullable = false)
    private Lab lab;

    @Column(name = "event_type", nullable = false, length = 40)
    private String eventType;

    @Column(name = "power_w")
    private Double powerW;

    @Column(name = "threshold_w")
    private Double thresholdW;

    @Column(name = "description", length = 500)
    private String description;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt;

    protected PowerEvent() {
    }

    public PowerEvent(
            Lab lab,
            String eventType,
            Double powerW,
            Double thresholdW,
            String description) {

        this.lab = lab;
        this.eventType = eventType;
        this.powerW = powerW;
        this.thresholdW = thresholdW;
        this.description = description;
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Lab getLab() {
        return lab;
    }

    public String getEventType() {
        return eventType;
    }

    public Double getPowerW() {
        return powerW;
    }

    public Double getThresholdW() {
        return thresholdW;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}