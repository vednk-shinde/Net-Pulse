package com.netpulse.dashboard;

import com.netpulse.dashboard.controller.AlertHistoryController;
import com.netpulse.dashboard.model.AlertEvent;
import com.netpulse.dashboard.websocket.AlertBroadcaster;
import com.netpulse.dashboard.websocket.AlertHistoryStore;
import org.junit.jupiter.api.Test;
import org.springframework.messaging.simp.SimpMessagingTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

class DashboardComponentsTest {

    private static AlertEvent event(String device) {
        return new AlertEvent(device, "CPU_LOAD", "CRITICAL", 99, "hot", 1L);
    }

    @Test
    void broadcaster_publishesToAlertsTopic() {
        SimpMessagingTemplate template = mock(SimpMessagingTemplate.class);
        AlertEvent e = event("r1");

        new AlertBroadcaster(template).broadcast(e);

        verify(template).convertAndSend("/topic/alerts", e);
    }

    @Test
    void controller_returnsStoredAlertsNewestFirst() {
        AlertHistoryStore store = new AlertHistoryStore();
        store.add(event("first"));
        store.add(event("second"));

        List<AlertEvent> alerts = new AlertHistoryController(store).recentAlerts();

        assertEquals(List.of("second", "first"), alerts.stream().map(AlertEvent::deviceId).toList());
    }

    @Test
    void controller_returnsEmptyListWhenNothingStored() {
        assertTrue(new AlertHistoryController(new AlertHistoryStore()).recentAlerts().isEmpty());
    }
}
