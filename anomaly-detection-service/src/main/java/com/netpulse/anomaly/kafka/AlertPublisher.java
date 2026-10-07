package com.netpulse.anomaly.kafka;

import com.netpulse.anomaly.model.AlertEvent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;

@Component
public class AlertPublisher {

    private static final Logger log = LoggerFactory.getLogger(AlertPublisher.class);

    private final KafkaTemplate<String, AlertEvent> kafkaTemplate;

    @Value("${netpulse.kafka.topics.alerts}")
    private String topic;

    public AlertPublisher(KafkaTemplate<String, AlertEvent> kafkaTemplate) {
        this.kafkaTemplate = kafkaTemplate;
    }

    public void publish(AlertEvent event) {
        kafkaTemplate.send(topic, event.deviceId(), event)
                .whenComplete((result, ex) -> {
                    if (ex != null) {
                        log.error("Failed to publish alert for device {}", event.deviceId(), ex);
                    }
                });
    }
}
