package com.netpulse.dashboard.controller;

import com.netpulse.dashboard.model.AlertEvent;
import com.netpulse.dashboard.websocket.AlertHistoryStore;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/alerts")
public class AlertHistoryController {

    private final AlertHistoryStore historyStore;

    public AlertHistoryController(AlertHistoryStore historyStore) {
        this.historyStore = historyStore;
    }

    @GetMapping
    public List<AlertEvent> recentAlerts() {
        return historyStore.recent();
    }
}
