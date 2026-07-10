package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

import com.sample.sandbox.Service.Section6_svc;

// Fallback & Rollback Tests
@RestController
@RequestMapping("/api/test/fallback")
@Tag(name = "Section 6: Fallback & Rollback Tests", description = "Endpoints for fallback recovery, rollback, and state consistency verification.")
public class Section6 {

    @Autowired
    private Section6_svc section6_svc;

    // 6.a - Rollback Alias Flip Test - Flip routing back to Heritage and confirm correct flow.
    @PostMapping("/rollback-flip")
    @Operation(summary = "1. Rollback Alias Flip Validation", description = "Simulates a rollback flip and validates alias recovery paths.")
    public ResponseEntity<Map<String, Object>> executeRollbackFlip(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQmgr,
            @RequestParam String productionAlias,
            @RequestParam String productionQueue,
            @RequestParam String stagingAlias,
            @RequestParam String stagingQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Rollback Alias Flip Test");
        
        Map<String, Object> result = section6_svc.executeRoutingFlipSimulation(sourceQmgr, targetQmgr, productionAlias, productionQueue, stagingAlias, stagingQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    // 6.b - Legacy Channel Reactivation Test - Ensure old channels can still activate if rollback is required.
    @PostMapping("/channel-reactivation")
    @Operation(summary = "2. Channel Reactivation Test", description = "Trials legacy channel activation and validates its replay path for failover recovery.")
    public ResponseEntity<Map<String, Object>> executeChannelActivation(
            @RequestParam String sourceQmgr,
            @RequestParam String legacyChannel) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Legacy Channel Reactivation Test");

        Map<String, Object> result = section6_svc.executeChannelReactivationTest(sourceQmgr, legacyChannel);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    // 6.c - State Consistency Diff Test - Compare pre- vs post-migration definitions for drift detection.
    @GetMapping("/consistency-diff")
    @Operation(summary = "3. State Consistency Diff", description = "Compares source and target queue state to detect synchronization differences.")
    public ResponseEntity<Map<String, Object>> checkConsistencyDiff(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQmgr,
            @RequestParam String sourceQueue,
            @RequestParam String targetQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "State Consistency Diff Test");

        Map<String, Object> result = section6_svc.executeStateConsistencyDiff(sourceQmgr, targetQmgr, sourceQueue, targetQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }
}
