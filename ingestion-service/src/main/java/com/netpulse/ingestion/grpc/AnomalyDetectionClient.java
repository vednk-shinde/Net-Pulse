package com.netpulse.ingestion.grpc;

import com.netpulse.grpc.AnomalyDetectionGrpc;
import com.netpulse.grpc.MetricRequest;
import com.netpulse.grpc.MetricResponse;
import com.netpulse.ingestion.model.DeviceMetric;
import net.devh.boot.grpc.client.inject.GrpcClient;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AnomalyDetectionClient {

    private static final Logger log = LoggerFactory.getLogger(AnomalyDetectionClient.class);

    @GrpcClient("anomaly-detection-service")
    private AnomalyDetectionGrpc.AnomalyDetectionBlockingStub stub;

    public void analyze(DeviceMetric metric) {
        MetricRequest request = MetricRequest.newBuilder()
                .setDeviceId(metric.getDeviceId())
                .setMetricType(metric.getMetricType())
                .setValue(metric.getValue())
                .setRecordedAtEpochMs(metric.getRecordedAtEpochMs())
                .build();

        try {
            MetricResponse response = stub.analyzeMetric(request);
            if (response.getAnomalyDetected()) {
                log.info("Anomaly confirmed for {} [{}]: {} ({})",
                        metric.getDeviceId(), metric.getMetricType(),
                        response.getSeverity(), response.getMessage());
            }
        } catch (Exception ex) {
            log.error("gRPC call to anomaly-detection-service failed for device {}",
                    metric.getDeviceId(), ex);
        }
    }
}
