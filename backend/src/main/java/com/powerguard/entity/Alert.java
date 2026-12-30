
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
@Table(name = "alerts")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "lab_id", nullable = false)
    private Lab lab;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "reading_id")
    private Reading reading;

    @Column(name = "alert_type", nullable = false, length = 50)
    private String alertType;

    @Column(nullable = false, length = 20)
    private String severity;

    @Column(nullable = false, length = 500)
    private String message;

    @Column(name = "detected_power_w", nullable = false)
    private Double detectedPowerW;

    @Column(name = "expected_power_w", nullable = false)
    private Double expectedPowerW;

    @Column(nullable = false, length = 20)
    private String status = "OPEN";

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    protected Alert() {
    }

    public Alert(Lab lab, Reading reading, String alertType,
                 String severity, String message,
                 Double detectedPowerW, Double expectedPowerW) {

        this.lab = lab;
        this.reading = reading;
        this.alertType = alertType;
        this.severity = severity;
        this.message = message;
        this.detectedPowerW = detectedPowerW;
        this.expectedPowerW = expectedPowerW;
        this.status = "OPEN";
        this.createdAt = LocalDateTime.now();
    }

    public Long getId() {
        return id;
    }

    public Lab getLab() {
        return lab;
    }

    public Reading getReading() {
        return reading;
    }

    public String getAlertType() {
        return alertType;
    }

    public String getSeverity() {
        return severity;
    }

    public String getMessage() {
        return message;
    }

    public Double getDetectedPowerW() {
        return detectedPowerW;
    }

    public Double getExpectedPowerW() {
        return expectedPowerW;
    }

    public String getStatus() {
        return status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
