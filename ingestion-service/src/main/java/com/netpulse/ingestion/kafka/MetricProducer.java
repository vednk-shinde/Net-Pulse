package com.netpulse.ingestion.kafka;

import com.netpulse.ingestion.model.DeviceMetric;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class MetricProducer {

    private static final Logger log = LoggerFactory.getLogger(MetricProducer.class);

    private final KafkaTemplate<String, DeviceMetric> kafkaTemplate;

    @Value("${netpulse.kafka.topics.device-metrics}")
    private String topic;

    public MetricProducer(KafkaTemplate<String, DeviceMetric> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(DeviceMetric metric) {
        kafkaTemplate.send(topic, metric.getDeviceId(), metric)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish metric for device {}", metric.getDeviceId(), ex);
                    } else {
                        log.debug("Published metric: {}", metric);
                    }
                });
    }
}
