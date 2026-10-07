package com.netpulse.anomaly.grpc;

import com.netpulse.anomaly.kafka.AlertPublisher;
import com.netpulse.anomaly.model.Alert;
import com.netpulse.anomaly.model.AlertEvent;
import com.netpulse.anomaly.repository.AlertRepository;
import com.netpulse.anomaly.service.AnomalyEngine;
import com.netpulse.anomaly.service.EvaluationResult;
import com.netpulse.grpc.AnomalyDetectionGrpc;
import com.netpulse.grpc.MetricRequest;
import com.netpulse.grpc.MetricResponse;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

import java.time.Instant;

@GrpcService
public class AnomalyDetectionGrpcService extends AnomalyDetectionGrpc.AnomalyDetectionImplBase {

    private final AnomalyEngine anomalyEngine;
    private final AlertRepository alertRepository;
    private final AlertPublisher alertPublisher;

    public AnomalyDetectionGrpcService(AnomalyEngine anomalyEngine,
                                        AlertRepository alertRepository,
                                        AlertPublisher alertPublisher) {
        this.anomalyEngine = anomalyEngine;
        this.alertRepository = alertRepository;
        this.alertPublisher = alertPublisher;
    }

    @Override
    public void analyzeMetric(MetricRequest request, StreamObserver<MetricResponse> responseObserver) {
        EvaluationResult result = anomalyEngine.evaluate(
                request.getDeviceId(), request.getMetricType(), request.getValue());

        if (result.anomalyDetected()) {
            Instant triggeredAt = Instant.now();

            alertRepository.save(new Alert(
                    request.getDeviceId(),
                    request.getMetricType(),
                    result.severity(),
                    request.getValue(),
                    result.message(),
                    triggeredAt));

            alertPublisher.publish(new AlertEvent(
                    request.getDeviceId(),
                    request.getMetricType(),
                    result.severity(),
                    request.getValue(),
                    result.message(),
                    triggeredAt.toEpochMilli()));
        }

        MetricResponse response = MetricResponse.newBuilder()
                .setAnomalyDetected(result.anomalyDetected())
                .setSeverity(result.severity())
                .setMessage(result.message())
                .build();

        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}
