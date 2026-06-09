package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.sample.sandbox.Service.MqAliasTestingService;

import java.util.Map;

@RestController
@RequestMapping("/api/test/alias-routing")
@Tag(name = "Alias & Routing Tests", description = "Validate MQ alias configurations and routing behaviours for the Heritage to NGDC transition.")
public class Section4 {

    @Autowired
    private MqAliasTestingService mqAliasTestingService;

    @PostMapping("/alias-queues-resolution")
    @Operation(summary = "1. Alias Resolution Test", description = "Ensure alias queues resolve to expected targets.")
    public ResponseEntity<Map<String, Object>> testAliasQueueResolution(
            @RequestParam String sourceQmgr) {
        Map<String, Object> report1 = mqAliasTestingService.executeAliasResolutionTest(sourceQmgr, "PRODUCTION.Q", "HERITAGE.Q");
        Map<String, Object> report2 = mqAliasTestingService.executeAliasResolutionTest(sourceQmgr, "STAGING.Q", "NGDC.Q");
        return ResponseEntity.ok(Map.of("productionAliasTest", report1, "stagingAliasTest", report2));
    }

    @PostMapping("/routing-flip-simulation")
    @Operation(summary = "2. Routing Flip Simulation", description = "Validate Heritage -> NGDC routing flip without real traffic.")
    public ResponseEntity<Map<String, Object>> routingFlipSimulation(
            @RequestParam String sourceQmgr, @RequestParam String targetQmgr) {
        return ResponseEntity.ok(mqAliasTestingService.executeRoutingFlipSimulation(sourceQmgr, targetQmgr, "PRODUCTION.Q", "STAGING.Q", "HERITAGE.Q", "NGDC.Q"));
    }

    @PostMapping("/blue-green-alias")
    @Operation(summary = "3. Blue/Green Alias Test", description = "Confirm alias behaviour across dual destinations.")
    public ResponseEntity<Map<String, Object>> testBlueGreenAlias(
            @RequestParam String sourceQmgr) {
        return ResponseEntity.ok(mqAliasTestingService.executeBlueGreenTest(sourceQmgr, "PRODUCTION.Q", "STAGING.Q", "HERITAGE.Q", "NGDC.Q"));
    }
}
