package com.netpulse.anomaly;

import com.netpulse.anomaly.cache.DeviceStateCache;
import com.netpulse.anomaly.service.AnomalyEngine;
import com.netpulse.anomaly.service.EvaluationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AnomalyEngineTest {

    private DeviceStateCache cache;
    private AnomalyEngine engine;

    @BeforeEach
    void setUp() {
        cache = mock(DeviceStateCache.class);
        engine = new AnomalyEngine(cache);
    }

    @Test
    void normalReading_doesNotTriggerAnomaly() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(40.0));

        EvaluationResult result = engine.evaluate("router-core-01", "CPU_LOAD", 45.0);

        assertFalse(result.anomalyDetected());
        assertEquals("NONE", result.severity());
    }

    @Test
    void criticalReading_triggersImmediateAnomaly() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(95.0));

        EvaluationResult result = engine.evaluate("router-core-01", "CPU_LOAD", 95.0);

        assertTrue(result.anomalyDetected());
        assertEquals("CRITICAL", result.severity());
    }

    @Test
    void singleWarningReading_doesNotTriggerAlone() {
        // Only one warning-level reading in the window -> should not fire yet.
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(85.0));

        EvaluationResult result = engine.evaluate("router-core-01", "CPU_LOAD", 85.0);

        assertFalse(result.anomalyDetected());
    }

    @Test
    void sustainedWarningReadings_triggerAnomaly() {
        // Three consecutive warning-level readings in the rolling window -> should fire.
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(85.0, 86.0, 87.0));

        EvaluationResult result = engine.evaluate("router-core-01", "CPU_LOAD", 85.0);

        assertTrue(result.anomalyDetected());
        assertEquals("WARNING", result.severity());
    }

    @Test
    void lowThroughput_isTreatedAsAnomaly() {
        // THROUGHPUT_MBPS is a "lower is worse" metric.
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(40.0));

        EvaluationResult result = engine.evaluate("switch-edge-01", "THROUGHPUT_MBPS", 40.0);

        assertTrue(result.anomalyDetected());
        assertEquals("CRITICAL", result.severity());
    }

    @Test
    void unknownMetricType_isIgnored() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(1.0));

        EvaluationResult result = engine.evaluate("router-core-01", "UNKNOWN_METRIC", 1.0);

        assertFalse(result.anomalyDetected());
    }
}
