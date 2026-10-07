package com.netpulse.anomaly.repository;

import com.netpulse.anomaly.model.Alert;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AlertRepository extends JpaRepository<Alert, Long> {
    List<Alert> findTop50ByOrderByTriggeredAtDesc();
    List<Alert> findByDeviceIdOrderByTriggeredAtDesc(String deviceId);
}
