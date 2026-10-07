package com.netpulse.anomaly.model;

import jakarta.persistence.*;

import java.time.Instant;

@Entity
@Table(name = "alert")
public class Alert {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private String deviceId;

    @Column(nullable = false)
    private String metricType;

    @Column(nullable = false)
    private String severity;

    @Column(nullable = false)
    private double value;

    @Column(nullable = false)
    private String message;

    @Column(nullable = false)
    private Instant triggeredAt;

    public Alert() {
    }

    public Alert(String deviceId, String metricType, String severity, double value,
                 String message, Instant triggeredAt) {
        this.deviceId = deviceId;
        this.metricType = metricType;
        this.severity = severity;
        this.value = value;
        this.message = message;
        this.triggeredAt = triggeredAt;
    }

    public Long getId() {
        return id;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getMetricType() {
        return metricType;
    }

    public String getSeverity() {
        return severity;
    }

    public double getValue() {
        return value;
    }

    public String getMessage() {
        return message;
    }

    public Instant getTriggeredAt() {
        return triggeredAt;
    }
}
