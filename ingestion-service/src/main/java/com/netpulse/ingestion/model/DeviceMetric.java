package com.netpulse.ingestion.model;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Plain telemetry reading produced by a (simulated) network device
 * and carried through Kafka as JSON.
 */
public class DeviceMetric {

    private String deviceId;
    private String metricType;
    private double value;
    private long recordedAtEpochMs;

    public DeviceMetric() {
    }

    @JsonCreator
    public DeviceMetric(
            @JsonProperty("deviceId") String deviceId,
            @JsonProperty("metricType") String metricType,
            @JsonProperty("value") double value,
            @JsonProperty("recordedAtEpochMs") long recordedAtEpochMs) {
        this.deviceId = deviceId;
        this.metricType = metricType;
        this.value = value;
        this.recordedAtEpochMs = recordedAtEpochMs;
    }

    public String getDeviceId() {
        return deviceId;
    }

    public String getMetricType() {
        return metricType;
    }

    public double getValue() {
        return value;
    }

    public long getRecordedAtEpochMs() {
        return recordedAtEpochMs;
    }

    @Override
    public String toString() {
        return "DeviceMetric{deviceId='%s', metricType='%s', value=%s, recordedAtEpochMs=%d}"
                .formatted(deviceId, metricType, value, recordedAtEpochMs);
    }
}
