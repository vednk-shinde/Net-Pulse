package com.netpulse.anomaly;

import com.netpulse.anomaly.kafka.AlertPublisher;
import com.netpulse.anomaly.model.AlertEvent;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class AlertPublisherTest {

    private static final AlertEvent EVENT = new AlertEvent("sw-1", "LATENCY_MS", "WARNING", 130, "slow", 1L);

    @SuppressWarnings("unchecked")
    private AlertPublisher publisherReturning(KafkaTemplate<String, AlertEvent> template,
                                              CompletableFuture<SendResult<String, AlertEvent>> future) {
        when(template.send("alerts", "sw-1", EVENT)).thenReturn(future);
        AlertPublisher publisher = new AlertPublisher(template);
        ReflectionTestUtils.setField(publisher, "topic", "alerts");
        return publisher;
    }

    @SuppressWarnings("unchecked")
    @Test
    void publish_sendsEventKeyedByDeviceToConfiguredTopic() {
        KafkaTemplate<String, AlertEvent> template = mock(KafkaTemplate.class);
        AlertPublisher publisher = publisherReturning(template, new CompletableFuture<>());

        publisher.publish(EVENT);

        verify(template).send("alerts", "sw-1", EVENT);
    }

    @SuppressWarnings("unchecked")
    @Test
    void publish_toleratesBrokerFailureWithoutThrowing() {
        KafkaTemplate<String, AlertEvent> template = mock(KafkaTemplate.class);
        CompletableFuture<SendResult<String, AlertEvent>> failed = new CompletableFuture<>();
        failed.completeExceptionally(new IllegalStateException("broker down"));
        AlertPublisher publisher = publisherReturning(template, failed);

        assertDoesNotThrow(() -> publisher.publish(EVENT));
    }
}
