package com.sample.sandbox.Controllers;

import com.sample.sandbox.Service.MqMonitoringTestService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test/monitoring")
public class Section7 {

    private final MqMonitoringTestService monitoringTestService;

    public Section7(MqMonitoringTestService monitoringTestService) {
        this.monitoringTestService = monitoringTestService;
    }

    @PostMapping("/heartbeat")
    public ResponseEntity<Map<String, Object>> runHeartbeat(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Synthetic Heartbeat Check");
        
        Map<String, Object> result = monitoringTestService.executeRoundTripTest(sourceQmgr, targetQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/event-feed")
    public ResponseEntity<Map<String, Object>> checkEventFeed(@RequestParam String sourceQmgr) {
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "MQ Native Event Feed Audit");

        Map<String, Object> result = monitoringTestService.executeEventFeedTest(sourceQmgr);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/alert-validation")
    public ResponseEntity<Map<String, Object>> validateAlertThresholds(
            @RequestParam String sourceQmgr,
            @RequestParam String testQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Alert Verification Simulation");

        Map<String, Object> result = monitoringTestService.executeDepthBehaviorTest(sourceQmgr, testQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }
}
