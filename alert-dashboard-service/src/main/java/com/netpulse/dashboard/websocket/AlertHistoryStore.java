package com.netpulse.dashboard.websocket;

import com.netpulse.dashboard.model.AlertEvent;
import org.springframework.stereotype.Component;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Small in-memory ring buffer of recent alerts, so the dashboard REST API
 * has something to serve without every query hitting the upstream
 * anomaly-detection-service's database directly.
 */
@Component
public class AlertHistoryStore {

    private static final int MAX_SIZE = 200;

    private final Deque<AlertEvent> recent = new ArrayDeque<>();
    private final ReentrantLock lock = new ReentrantLock();

    public void add(AlertEvent event) {
        lock.lock();
        try {
            recent.addFirst(event);
            while (recent.size() > MAX_SIZE) {
                recent.removeLast();
            }
        } finally {
            lock.unlock();
        }
    }

    public List<AlertEvent> recent() {
        lock.lock();
        try {
            return List.copyOf(recent);
        } finally {
            lock.unlock();
        }
    }
}
