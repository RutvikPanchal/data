package com.sample.sandbox.Controllers;

import com.sample.sandbox.Service.MqFallbackTestingService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/test/fallback")
public class Section6 {

    private final MqFallbackTestingService fallbackTestService;

    public Section6(MqFallbackTestingService fallbackTestService) {
        this.fallbackTestService = fallbackTestService;
    }

    @PostMapping("/rollback-flip")
    public ResponseEntity<Map<String, Object>> executeRollbackFlip(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQmgr) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Rollback Alias Flip Test");
        
        Map<String, Object> result = fallbackTestService.executeRoutingFlipSimulation(sourceQmgr, targetQmgr, "PRODUCTION.Q", "STAGING.Q", "HERITAGE.Q", "NGDC.Q");
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    @PostMapping("/channel-reactivation")
    public ResponseEntity<Map<String, Object>> executeChannelActivation(
            @RequestParam String sourceQmgr,
            @RequestParam String legacyChannel) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "Legacy Channel Reactivation Test");

        Map<String, Object> result = fallbackTestService.executeChannelReactivationTest(sourceQmgr, legacyChannel);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }

    @GetMapping("/consistency-diff")
    public ResponseEntity<Map<String, Object>> checkConsistencyDiff(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQmgr,
            @RequestParam String sourceQueue,
            @RequestParam String targetQueue) {
        
        Map<String, Object> response = new HashMap<>();
        response.put("testSuiteSegment", "State Consistency Diff Test");

        Map<String, Object> result = fallbackTestService.executeStateConsistencyDiff(sourceQmgr, targetQmgr, sourceQueue, targetQueue);
        response.putAll(result);
        return ResponseEntity.ok(response);
    }
}
