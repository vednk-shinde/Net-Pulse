package com.netpulse.dashboard.websocket;

import com.netpulse.dashboard.model.AlertEvent;
import org.springframework.messaging.simp.SimpMessagingTemplate;
import org.springframework.stereotype.Component;

@Component
public class AlertBroadcaster {

    private final SimpMessagingTemplate messagingTemplate;

    public AlertBroadcaster(SimpMessagingTemplate messagingTemplate) {
        this.messagingTemplate = messagingTemplate;
    }

    public void broadcast(AlertEvent event) {
        messagingTemplate.convertAndSend("/topic/alerts", event);
    }
}
