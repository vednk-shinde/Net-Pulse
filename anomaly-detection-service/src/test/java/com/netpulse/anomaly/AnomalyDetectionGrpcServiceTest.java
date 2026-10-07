package com.netpulse.anomaly;

import com.netpulse.anomaly.grpc.AnomalyDetectionGrpcService;
import com.netpulse.anomaly.kafka.AlertPublisher;
import com.netpulse.anomaly.model.Alert;
import com.netpulse.anomaly.model.AlertEvent;
import com.netpulse.anomaly.repository.AlertRepository;
import com.netpulse.anomaly.service.AnomalyEngine;
import com.netpulse.anomaly.service.EvaluationResult;
import com.netpulse.grpc.MetricRequest;
import com.netpulse.grpc.MetricResponse;
import io.grpc.stub.StreamObserver;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AnomalyDetectionGrpcServiceTest {

    private AnomalyEngine engine;
    private AlertRepository repository;
    private AlertPublisher publisher;
    private AnomalyDetectionGrpcService service;

    @BeforeEach
    void setUp() {
        engine = mock(AnomalyEngine.class);
        repository = mock(AlertRepository.class);
        publisher = mock(AlertPublisher.class);
        service = new AnomalyDetectionGrpcService(engine, repository, publisher);
    }

    private static MetricRequest request() {
        return MetricRequest.newBuilder()
                .setDeviceId("router-core-01").setMetricType("CPU_LOAD")
                .setValue(97.0).setRecordedAtEpochMs(1L).build();
    }

    @SuppressWarnings("unchecked")
    @Test
    void anomaly_isPersistedPublishedAndReturned() {
        when(engine.evaluate("router-core-01", "CPU_LOAD", 97.0))
                .thenReturn(new EvaluationResult(true, "CRITICAL", "too hot"));
        StreamObserver<MetricResponse> observer = mock(StreamObserver.class);

        service.analyzeMetric(request(), observer);

        ArgumentCaptor<Alert> alert = ArgumentCaptor.forClass(Alert.class);
        verify(repository).save(alert.capture());
        assertEquals("CRITICAL", alert.getValue().getSeverity());
        assertEquals("router-core-01", alert.getValue().getDeviceId());

        ArgumentCaptor<AlertEvent> event = ArgumentCaptor.forClass(AlertEvent.class);
        verify(publisher).publish(event.capture());
        assertEquals(97.0, event.getValue().value());

        ArgumentCaptor<MetricResponse> response = ArgumentCaptor.forClass(MetricResponse.class);
        verify(observer).onNext(response.capture());
        verify(observer).onCompleted();
        assertTrue(response.getValue().getAnomalyDetected());
        assertEquals("CRITICAL", response.getValue().getSeverity());
    }

    @SuppressWarnings("unchecked")
    @Test
    void normalReading_isNotPersistedOrPublished() {
        when(engine.evaluate(any(), any(), anyDouble())).thenReturn(EvaluationResult.none());
        StreamObserver<MetricResponse> observer = mock(StreamObserver.class);

        service.analyzeMetric(request(), observer);

        verify(repository, never()).save(any());
        verify(publisher, never()).publish(any());
        ArgumentCaptor<MetricResponse> response = ArgumentCaptor.forClass(MetricResponse.class);
        verify(observer).onNext(response.capture());
        assertFalse(response.getValue().getAnomalyDetected());
        assertEquals("NONE", response.getValue().getSeverity());
    }
}
