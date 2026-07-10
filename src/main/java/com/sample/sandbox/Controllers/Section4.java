package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.sample.sandbox.Service.Section4_svc;

import java.util.Map;

// Alias & Routing Tests
@RestController
@RequestMapping("/api/test/alias-routing")
@Tag(name = "Section 4: Alias & Routing Tests", description = "Validate MQ alias configurations and routing behaviours for the Heritage to NGDC transition.")
public class Section4 {

    @Autowired
    private Section4_svc section4_svc;

    // 4.a - Alias Resolution Test - Ensure alias queues resolve to expected targets.
    @PostMapping("/alias-queues-resolution")
    @Operation(summary = "1. Alias Resolution Test", description = "Ensure alias queues resolve to expected targets.")
    public ResponseEntity<Map<String, Object>> testAliasQueueResolution(
            @RequestParam String sourceQmgr,
            @RequestParam String alias,
            @RequestParam String queue) {
        return ResponseEntity.ok(section4_svc.executeAliasResolutionTest(sourceQmgr, alias, queue));
    }

    // 4.b - Routing Flip Simulation - Validate Heritage -> NGDC routing flip without real traffic.
    @PostMapping("/routing-flip-simulation")
    @Operation(summary = "2. Routing Flip Simulation", description = "Validate Heritage -> NGDC routing flip without real traffic.")
    public ResponseEntity<Map<String, Object>> routingFlipSimulation(
            @RequestParam String sourceQmgr,
            @RequestParam String targetQmgr,
            @RequestParam String productionAlias,
            @RequestParam String productionQueue,
            @RequestParam String stagingAlias,
            @RequestParam String stagingQueue) {
        return ResponseEntity.ok(section4_svc.executeRoutingFlipSimulation(sourceQmgr, targetQmgr, productionAlias, productionQueue, stagingAlias, stagingQueue));
    }

    // 4.c - Blue/Green Alias Test - Confirm alias behaviour across dual destinations.
    @PostMapping("/blue-green-alias")
    @Operation(summary = "3. Blue/Green Alias Test", description = "Confirm alias behaviour across dual destinations.")
    public ResponseEntity<Map<String, Object>> testBlueGreenAlias(
            @RequestParam String sourceQmgr,
        @RequestParam String productionAlias,
            @RequestParam String productionQueue,
            @RequestParam String stagingAlias,
            @RequestParam String stagingQueue) {
        return ResponseEntity.ok(section4_svc.executeBlueGreenTest(sourceQmgr, productionAlias, productionQueue, stagingAlias, stagingQueue));
    }
}
