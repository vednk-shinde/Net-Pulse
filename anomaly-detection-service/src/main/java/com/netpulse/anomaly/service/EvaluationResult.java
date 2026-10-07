package com.netpulse.anomaly.service;

public record EvaluationResult(boolean anomalyDetected, String severity, String message) {

    public static EvaluationResult none() {
        return new EvaluationResult(false, "NONE", "Within normal range");
    }
}
