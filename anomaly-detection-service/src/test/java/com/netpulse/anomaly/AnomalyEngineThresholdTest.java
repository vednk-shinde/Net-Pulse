package com.netpulse.anomaly;

import com.netpulse.anomaly.cache.DeviceStateCache;
import com.netpulse.anomaly.service.AnomalyEngine;
import com.netpulse.anomaly.service.EvaluationResult;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnomalyEngineThresholdTest {

    private DeviceStateCache cache;
    private AnomalyEngine engine;

    @BeforeEach
    void setUp() {
        cache = mock(DeviceStateCache.class);
        engine = new AnomalyEngine(cache);
    }

    @ParameterizedTest
    @CsvSource({
            "CPU_LOAD,93",
            "LATENCY_MS,300",
            "PACKET_LOSS_PCT,9",
            "THROUGHPUT_MBPS,10"
    })
    void criticalBreach_isReportedImmediatelyForEveryMetric(String metric, double value) {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble())).thenReturn(List.of(value));

        EvaluationResult result = engine.evaluate("dev", metric, value);

        assertTrue(result.anomalyDetected());
        assertEquals("CRITICAL", result.severity());
        verify(cache).setLastStatus("dev", "CRITICAL");
    }

    @Test
    void sustainedLowThroughput_isWarning() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(120.0, 130.0, 140.0));

        EvaluationResult result = engine.evaluate("dev", "THROUGHPUT_MBPS", 120);

        assertTrue(result.anomalyDetected());
        assertEquals("WARNING", result.severity());
        verify(cache).setLastStatus("dev", "WARNING");
    }

    @Test
    void singleWarningSample_isTreatedAsNoise() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble()))
                .thenReturn(List.of(85.0, 40.0, 41.0));

        EvaluationResult result = engine.evaluate("dev", "CPU_LOAD", 85);

        assertFalse(result.anomalyDetected());
        verify(cache).setLastStatus("dev", "NORMAL");
    }

    @Test
    void warningWithShortWindow_isNotYetSustained() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble())).thenReturn(List.of(85.0, 86.0));

        assertFalse(engine.evaluate("dev", "CPU_LOAD", 85).anomalyDetected());
    }

    @Test
    void unknownMetricType_isIgnored() {
        when(cache.recordAndGetWindow(anyString(), anyString(), anyDouble())).thenReturn(List.of(1.0));

        EvaluationResult result = engine.evaluate("dev", "FAN_SPEED", 9999);

        assertFalse(result.anomalyDetected());
        assertEquals("NONE", result.severity());
    }

    @Test
    void evaluationResultNone_describesNormalRange() {
        assertEquals("Within normal range", EvaluationResult.none().message());
    }
}
