package com.netpulse.dashboard.kafka;

import com.netpulse.dashboard.model.AlertEvent;
import com.netpulse.dashboard.websocket.AlertBroadcaster;
import com.netpulse.dashboard.websocket.AlertHistoryStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.stereotype.Component;

@Component
public class AlertConsumer {

    private static final Logger log = LoggerFactory.getLogger(AlertConsumer.class);

    private final AlertBroadcaster broadcaster;
    private final AlertHistoryStore historyStore;

    public AlertConsumer(AlertBroadcaster broadcaster, AlertHistoryStore historyStore) {
        this.broadcaster = broadcaster;
        this.historyStore = historyStore;
    }

    @KafkaListener(topics = "${netpulse.kafka.topics.alerts}", groupId = "alert-dashboard-service")
    public void onAlert(AlertEvent event) {
        log.info("Received alert: {}", event);
        historyStore.add(event);
        broadcaster.broadcast(event);
    }
}
