package com.netpulse.dashboard;

import com.netpulse.dashboard.kafka.AlertConsumer;
import com.netpulse.dashboard.model.AlertEvent;
import com.netpulse.dashboard.websocket.AlertBroadcaster;
import com.netpulse.dashboard.websocket.AlertHistoryStore;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AlertConsumerTest {

    @Test
    void onAlert_storesAndBroadcastsEvent() {
        AlertBroadcaster broadcaster = mock(AlertBroadcaster.class);
        AlertHistoryStore historyStore = new AlertHistoryStore();
        AlertConsumer consumer = new AlertConsumer(broadcaster, historyStore);

        AlertEvent event = new AlertEvent("router-core-01", "CPU_LOAD", "CRITICAL",
                97.5, "CPU_LOAD on router-core-01 hit 97.50", System.currentTimeMillis());

        consumer.onAlert(event);

        verify(broadcaster, times(1)).broadcast(event);
        assertEquals(1, historyStore.recent().size());
        assertEquals("router-core-01", historyStore.recent().get(0).deviceId());
    }

    @Test
    void historyStore_capsAtMaxSizeKeepingMostRecentFirst() {
        AlertBroadcaster broadcaster = mock(AlertBroadcaster.class);
        AlertHistoryStore historyStore = new AlertHistoryStore();
        AlertConsumer consumer = new AlertConsumer(broadcaster, historyStore);

        for (int i = 0; i < 250; i++) {
            consumer.onAlert(new AlertEvent("device-" + i, "CPU_LOAD", "WARNING",
                    80 + i, "warning " + i, System.currentTimeMillis()));
        }

        assertEquals(200, historyStore.recent().size());
        assertEquals("device-249", historyStore.recent().get(0).deviceId());
    }
}
