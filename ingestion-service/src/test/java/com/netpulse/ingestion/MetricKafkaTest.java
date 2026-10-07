package com.netpulse.ingestion;

import com.netpulse.ingestion.grpc.AnomalyDetectionClient;
import com.netpulse.ingestion.kafka.MetricConsumer;
import com.netpulse.ingestion.kafka.MetricProducer;
import com.netpulse.ingestion.model.DeviceMetric;
import org.junit.jupiter.api.Test;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.support.SendResult;
import org.springframework.test.util.ReflectionTestUtils;

import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class MetricKafkaTest {

    private final AnomalyDetectionClient client = mock(AnomalyDetectionClient.class);
    private final MetricConsumer consumer = new MetricConsumer(client);

    @Test
    void consumer_forwardsValidMetricToAnomalyService() {
        DeviceMetric metric = new DeviceMetric("r1", "CPU_LOAD", 50, 1L);

        consumer.onMetric(metric);

        verify(client).analyze(metric);
    }

    @Test
    void consumer_dropsMetricsMissingRequiredFields() {
        consumer.onMetric(new DeviceMetric(null, "CPU_LOAD", 50, 1L));
        consumer.onMetric(new DeviceMetric("  ", "CPU_LOAD", 50, 1L));
        consumer.onMetric(new DeviceMetric("r1", null, 50, 1L));
        consumer.onMetric(new DeviceMetric("r1", "CPU_LOAD", 50, 0L));

        verify(client, never()).analyze(any());
    }

    @SuppressWarnings("unchecked")
    @Test
    void producer_sendsMetricKeyedByDeviceId() {
        KafkaTemplate<String, DeviceMetric> template = mock(KafkaTemplate.class);
        DeviceMetric metric = new DeviceMetric("r1", "CPU_LOAD", 50, 1L);
        when(template.send("device-metrics", "r1", metric))
                .thenReturn(CompletableFuture.completedFuture((SendResult<String, DeviceMetric>) null));
        MetricProducer producer = new MetricProducer(template);
        ReflectionTestUtils.setField(producer, "topic", "device-metrics");

        producer.publish(metric);

        verify(template).send("device-metrics", "r1", metric);
    }

    @Test
    void metric_toStringIncludesKeyFields() {
        String text = new DeviceMetric("r1", "CPU_LOAD", 50, 1L).toString();
        assertTrue(text.contains("r1") && text.contains("CPU_LOAD"));
    }
}
