package com.netpulse.anomaly;

import com.netpulse.anomaly.model.Alert;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AlertEntityTest {

    @Test
    void constructor_exposesAllFields() {
        Instant now = Instant.now();

        Alert alert = new Alert("sw-1", "LATENCY_MS", "WARNING", 130.0, "slow", now);

        assertNull(alert.getId());
        assertEquals("sw-1", alert.getDeviceId());
        assertEquals("LATENCY_MS", alert.getMetricType());
        assertEquals("WARNING", alert.getSeverity());
        assertEquals(130.0, alert.getValue());
        assertEquals("slow", alert.getMessage());
        assertEquals(now, alert.getTriggeredAt());
    }
}
