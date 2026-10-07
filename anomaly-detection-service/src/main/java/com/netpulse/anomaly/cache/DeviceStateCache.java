package com.netpulse.anomaly.cache;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import java.time.Duration;
import java.util.List;

/**
 * Keeps a short rolling window of recent readings per (device, metric)
 * pair in Redis so the anomaly engine can distinguish a single noisy
 * spike from a sustained problem, without hitting PostgreSQL on every
 * evaluation.
 */
@Component
public class DeviceStateCache {

    private static final int WINDOW_SIZE = 5;
    private static final Duration TTL = Duration.ofMinutes(10);

    private final StringRedisTemplate redisTemplate;

    public DeviceStateCache(StringRedisTemplate redisTemplate) {
        this.redisTemplate = redisTemplate;
    }

    private String key(String deviceId, String metricType) {
        return "netpulse:device:%s:%s".formatted(deviceId, metricType);
    }

    /** Records a new reading and returns the current rolling window (oldest first). */
    public List<Double> recordAndGetWindow(String deviceId, String metricType, double value) {
        String key = key(deviceId, metricType);
        redisTemplate.opsForList().leftPush(key, String.valueOf(value));
        redisTemplate.opsForList().trim(key, 0, WINDOW_SIZE - 1);
        redisTemplate.expire(key, TTL);

        List<String> raw = redisTemplate.opsForList().range(key, 0, WINDOW_SIZE - 1);
        return raw == null ? List.of() : raw.stream().map(Double::parseDouble).toList();
    }

    public void setLastStatus(String deviceId, String status) {
        redisTemplate.opsForValue().set("netpulse:device:%s:status".formatted(deviceId), status, TTL);
    }

    public String getLastStatus(String deviceId) {
        return redisTemplate.opsForValue().get("netpulse:device:%s:status".formatted(deviceId));
    }
}
