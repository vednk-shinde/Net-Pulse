package com.netpulse.ingestion.simulator;

import com.netpulse.ingestion.kafka.MetricProducer;
import com.netpulse.ingestion.model.DeviceMetric;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Stands in for a real SNMP/NetFlow collector. Every tick it generates
 * a batch of plausible metric readings for a fixed pool of simulated
 * network devices and hands them to the Kafka producer.
 */
@Component
public class DeviceSimulator {

    private static final List<String> DEVICE_IDS = List.of(
            "router-core-01", "router-core-02", "switch-edge-01",
            "switch-edge-02", "switch-edge-03", "firewall-dmz-01");

    private static final List<String> METRIC_TYPES = List.of(
            "CPU_LOAD", "LATENCY_MS", "PACKET_LOSS_PCT", "THROUGHPUT_MBPS");

    private final MetricProducer producer;

    public DeviceSimulator(MetricProducer producer) {
        this.producer = producer;
    }

    @Scheduled(fixedDelayString = "${netpulse.simulator.interval-ms:2000}")
    public void tick() {
        for (String deviceId : DEVICE_IDS) {
            for (String metricType : METRIC_TYPES) {
                producer.publish(new DeviceMetric(
                        deviceId,
                        metricType,
                        generateValue(metricType),
                        System.currentTimeMillis()));
            }
        }
    }

    private double generateValue(String metricType) {
        ThreadLocalRandom rnd = ThreadLocalRandom.current();
        // Occasionally spike a value so the anomaly engine has something to catch.
        boolean spike = rnd.nextDouble() < 0.08;
        return switch (metricType) {
            case "CPU_LOAD" -> spike ? rnd.nextDouble(90, 100) : rnd.nextDouble(10, 70);
            case "LATENCY_MS" -> spike ? rnd.nextDouble(250, 500) : rnd.nextDouble(1, 60);
            case "PACKET_LOSS_PCT" -> spike ? rnd.nextDouble(8, 20) : rnd.nextDouble(0, 1.5);
            case "THROUGHPUT_MBPS" -> spike ? rnd.nextDouble(0, 5) : rnd.nextDouble(200, 950);
            default -> rnd.nextDouble(0, 100);
        };
    }
}
