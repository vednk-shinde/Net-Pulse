package com.netpulse.anomaly.service;

import com.netpulse.anomaly.cache.DeviceStateCache;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * Applies static thresholds plus a rolling-window "sustained breach" check
 * to each incoming reading, so a single noisy sample does not trigger a
 * false alarm on its own.
 */
@Component
public class AnomalyEngine {

    private record Threshold(double warning, double critical, boolean higherIsWorse) {
    }

    private static final Map<String, Threshold> THRESHOLDS = Map.of(
            "CPU_LOAD", new Threshold(80, 92, true),
            "LATENCY_MS", new Threshold(120, 250, true),
            "PACKET_LOSS_PCT", new Threshold(3, 7, true),
            "THROUGHPUT_MBPS", new Threshold(150, 50, false) // dropping below this is bad
    );

    private static final int SUSTAINED_BREACH_COUNT = 3;

    private final DeviceStateCache cache;

    public AnomalyEngine(DeviceStateCache cache) {
        this.cache = cache;
    }

    public EvaluationResult evaluate(String deviceId, String metricType, double value) {
        Threshold threshold = THRESHOLDS.get(metricType);
        List<Double> window = cache.recordAndGetWindow(deviceId, metricType, value);

        if (threshold == null) {
            return EvaluationResult.none();
        }

        String immediateSeverity = severityFor(value, threshold);
        if (immediateSeverity.equals("CRITICAL")) {
            cache.setLastStatus(deviceId, "CRITICAL");
            return new EvaluationResult(true, "CRITICAL",
                    "%s on %s hit %.2f, above critical threshold".formatted(metricType, deviceId, value));
        }

        if (immediateSeverity.equals("WARNING") && sustainedBreach(window, threshold)) {
            cache.setLastStatus(deviceId, "WARNING");
            return new EvaluationResult(true, "WARNING",
                    "%s on %s has been elevated (%.2f) across the last %d readings"
                            .formatted(metricType, deviceId, value, window.size()));
        }

        cache.setLastStatus(deviceId, "NORMAL");
        return EvaluationResult.none();
    }

    private String severityFor(double value, Threshold t) {
        boolean breachesCritical = t.higherIsWorse() ? value >= t.critical() : value <= t.critical();
        boolean breachesWarning = t.higherIsWorse() ? value >= t.warning() : value <= t.warning();
        if (breachesCritical) return "CRITICAL";
        if (breachesWarning) return "WARNING";
        return "NONE";
    }

    private boolean sustainedBreach(List<Double> window, Threshold t) {
        if (window.size() < SUSTAINED_BREACH_COUNT) {
            return false;
        }
        long breaches = window.stream()
                .limit(SUSTAINED_BREACH_COUNT)
                .filter(v -> t.higherIsWorse() ? v >= t.warning() : v <= t.warning())
                .count();
        return breaches >= SUSTAINED_BREACH_COUNT;
    }
}
