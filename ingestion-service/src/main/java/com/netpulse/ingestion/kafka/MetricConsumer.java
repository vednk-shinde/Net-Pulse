package com.netpulse.ingestion.kafka;

import com.netpulse.ingestion.grpc.AnomalyDetectionClient;
import com.netpulse.ingestion.model.DeviceMetric;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class MetricConsumer {

    private static final Logger log = LoggerFactory.getLogger(MetricConsumer.class);

    private final AnomalyDetectionClient anomalyDetectionClient;

    public MetricConsumer(AnomalyDetectionClient anomalyDetectionClient) {
        this.anomalyDetectionClient = anomalyDetectionClient;
    }

    @KafkaListener(topics = "${netpulse.kafka.topics.device-metrics}", groupId = "ingestion-service")
    public void onMetric(DeviceMetric metric) {
        if (!isValid(metric)) {
            log.warn("Discarding invalid metric: {}", metric);
            return;
        }
        anomalyDetectionClient.analyze(metric);
    }

    private boolean isValid(DeviceMetric metric) {
        return metric.getDeviceId() != null
                && !metric.getDeviceId().isBlank()
                && metric.getMetricType() != null
                && metric.getRecordedAtEpochMs() > 0;
    }
}
