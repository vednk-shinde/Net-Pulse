package com.netpulse.anomaly;

import com.netpulse.anomaly.cache.DeviceStateCache;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.data.redis.core.ListOperations;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.ValueOperations;

import java.time.Duration;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class DeviceStateCacheTest {

    private StringRedisTemplate redis;
    private ListOperations<String, String> listOps;
    private ValueOperations<String, String> valueOps;
    private DeviceStateCache cache;

    @SuppressWarnings("unchecked")
    @BeforeEach
    void setUp() {
        redis = mock(StringRedisTemplate.class);
        listOps = mock(ListOperations.class);
        valueOps = mock(ValueOperations.class);
        when(redis.opsForList()).thenReturn(listOps);
        when(redis.opsForValue()).thenReturn(valueOps);
        cache = new DeviceStateCache(redis);
    }

    @Test
    void recordAndGetWindow_pushesTrimsExpiresAndParsesValues() {
        String key = "netpulse:device:r1:CPU_LOAD";
        when(listOps.range(key, 0, 4)).thenReturn(List.of("95.5", "70.0"));

        List<Double> window = cache.recordAndGetWindow("r1", "CPU_LOAD", 95.5);

        assertEquals(List.of(95.5, 70.0), window);
        verify(listOps).leftPush(key, "95.5");
        verify(listOps).trim(key, 0, 4);
        verify(redis).expire(key, Duration.ofMinutes(10));
    }

    @Test
    void recordAndGetWindow_returnsEmptyListWhenRedisReturnsNull() {
        when(listOps.range(anyString(), anyLong(), anyLong())).thenReturn(null);

        assertTrue(cache.recordAndGetWindow("r1", "CPU_LOAD", 1.0).isEmpty());
    }

    @Test
    void lastStatus_isWrittenAndReadUnderDeviceKey() {
        when(valueOps.get("netpulse:device:r1:status")).thenReturn("CRITICAL");

        cache.setLastStatus("r1", "CRITICAL");

        verify(valueOps).set("netpulse:device:r1:status", "CRITICAL", Duration.ofMinutes(10));
        assertEquals("CRITICAL", cache.getLastStatus("r1"));
    }
}
