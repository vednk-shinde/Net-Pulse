package com.netpulse.ingestion;

import com.netpulse.ingestion.kafka.MetricProducer;
import com.netpulse.ingestion.model.DeviceMetric;
import com.netpulse.ingestion.simulator.DeviceSimulator;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class DeviceSimulatorTest {

    @Test
    void tick_publishesOneMetricPerDevicePerMetricType() {
        MetricProducer producer = mock(MetricProducer.class);
        DeviceSimulator simulator = new DeviceSimulator(producer);

        simulator.tick();

        // 6 devices x 4 metric types = 24 published readings per tick
        ArgumentCaptor<DeviceMetric> captor = ArgumentCaptor.forClass(DeviceMetric.class);
        verify(producer, times(24)).publish(captor.capture());

        List<DeviceMetric> published = captor.getAllValues();
        assertTrue(published.stream().allMatch(m -> m.getDeviceId() != null && !m.getDeviceId().isBlank()));
        assertTrue(published.stream().allMatch(m -> m.getRecordedAtEpochMs() > 0));
        assertTrue(published.stream().anyMatch(m -> m.getMetricType().equals("CPU_LOAD")));
        assertTrue(published.stream().anyMatch(m -> m.getMetricType().equals("LATENCY_MS")));
    }

    @Test
    void tick_generatesValuesWithinPlausibleBounds() {
        MetricProducer producer = mock(MetricProducer.class);
        DeviceSimulator simulator = new DeviceSimulator(producer);

        simulator.tick();

        ArgumentCaptor<DeviceMetric> captor = ArgumentCaptor.forClass(DeviceMetric.class);
        verify(producer, atLeastOnce()).publish(captor.capture());

        for (DeviceMetric m : captor.getAllValues()) {
            switch (m.getMetricType()) {
                case "CPU_LOAD", "PACKET_LOSS_PCT" -> assertTrue(m.getValue() >= 0 && m.getValue() <= 100);
                case "LATENCY_MS" -> assertTrue(m.getValue() >= 0 && m.getValue() <= 1000);
                case "THROUGHPUT_MBPS" -> assertTrue(m.getValue() >= 0 && m.getValue() <= 1000);
                default -> fail("Unexpected metric type: " + m.getMetricType());
            }
        }
    }
}
