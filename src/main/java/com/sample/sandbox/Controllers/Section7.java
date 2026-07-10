package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

import com.sample.sandbox.Service.Section7_svc;

// Monitoring & Observability Tests
@RestController
@RequestMapping("/api/test/monitoring")
@Tag(name = "Section 7: Monitoring & Alerting Tests", description = "Endpoints for synthetic monitoring checks, event feed audits, and alert threshold validation.")
public class Section7 {

    @Autowired
    private Section7_svc section7_svc;

    // 7.a - Synthetic Heartbeat Messages - Periodic probe messages for health verification.
    @PostMapping("/heartbeat")
    @Operation(summary = "1. Synthetic Heartbeat Check", description = "Sends a synthetic heartbeat message and validates the final queue receipt.")
    public ResponseEntity<Map<String, Object>> runHeartbeat(
            @RequestParam String sourceQmgr,
            @RequestParam String sourceQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Synthetic Heartbeat Check");
        
        Map<String, Object> result = section7_svc.executeRoundTripTest(sourceQmgr, sourceQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    // 7.b - MQ Event Feed Test - Validate queue and channel event message flow correctly.
    @GetMapping("/event-feed")
    @Operation(summary = "2. Event Feed Audit", description = "Validates MQ native event feed processing and subscription activity.")
    public ResponseEntity<Map<String, Object>> checkEventFeed(@RequestParam String sourceQmgr) {
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "MQ Native Event Feed Audit");

        Map<String, Object> result = section7_svc.executeEventFeedTest(sourceQmgr);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    // 7.c - Alert Validation Test - Trigger synthetic warnings to confirm alerting paths.
    @PostMapping("/alert-validation")
    @Operation(summary = "3. Alert Threshold Validation", description = "Validates alert rules by simulating threshold conditions against a target queue.")
    public ResponseEntity<Map<String, Object>> validateAlertThresholds(
            @RequestParam String sourceQmgr,
            @RequestParam String testQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Alert Verification Simulation");

        Map<String, Object> result = section7_svc.executeDepthBehaviorTest(sourceQmgr, testQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }
}
