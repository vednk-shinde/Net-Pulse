package com.netpulse.dashboard.model;

public record AlertEvent(
        String deviceId,
        String metricType,
        String severity,
        double value,
        String message,
        long triggeredAtEpochMs) {
}
