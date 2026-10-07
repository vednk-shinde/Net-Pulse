package com.netpulse.ingestion;

import com.netpulse.grpc.AnomalyDetectionGrpc;
import com.netpulse.grpc.MetricRequest;
import com.netpulse.grpc.MetricResponse;
import com.netpulse.ingestion.grpc.AnomalyDetectionClient;
import com.netpulse.ingestion.model.DeviceMetric;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnomalyDetectionClientTest {

    private AnomalyDetectionGrpc.AnomalyDetectionBlockingStub stub;
    private AnomalyDetectionClient client;

    @BeforeEach
    void setUp() {
        stub = mock(AnomalyDetectionGrpc.AnomalyDetectionBlockingStub.class);
        client = new AnomalyDetectionClient();
        ReflectionTestUtils.setField(client, "stub", stub);
    }

    @Test
    void analyze_mapsMetricOntoGrpcRequest() {
        when(stub.analyzeMetric(any())).thenReturn(MetricResponse.newBuilder()
                .setAnomalyDetected(true).setSeverity("CRITICAL").setMessage("hot").build());

        client.analyze(new DeviceMetric("r1", "CPU_LOAD", 97.5, 42L));

        ArgumentCaptor<MetricRequest> captor = ArgumentCaptor.forClass(MetricRequest.class);
        verify(stub).analyzeMetric(captor.capture());
        assertEquals("r1", captor.getValue().getDeviceId());
        assertEquals("CPU_LOAD", captor.getValue().getMetricType());
        assertEquals(97.5, captor.getValue().getValue());
        assertEquals(42L, captor.getValue().getRecordedAtEpochMs());
    }

    @Test
    void analyze_swallowsGrpcFailuresSoTheConsumerKeepsRunning() {
        when(stub.analyzeMetric(any())).thenThrow(new IllegalStateException("UNAVAILABLE"));

        assertDoesNotThrow(() -> client.analyze(new DeviceMetric("r1", "CPU_LOAD", 1, 1L)));
    }
}
