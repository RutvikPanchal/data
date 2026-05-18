package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.sample.sandbox.Service.MqCrossDcTestService;

import java.util.Map;

@RestController
@RequestMapping("/api/test/cross-dc")
@Tag(name = "Cross-Datacenter End-to-End Tests", description = "Validates routing engine structures, cluster boundaries, and performance metrics across NGDC and Heritage environments")
public class Section3 {

    @Autowired
    private MqCrossDcTestService crossDcService;

    @PostMapping("/queue-resolution")
    @Operation(summary = "1. Remote Queue Resolution Test", description = "Validates that a Remote Queue Definition's RNAME and RQMGR configurations exist and compile without syntax locks.")
    public ResponseEntity<Map<String, Object>> testQueueResolution(
            @RequestParam String sourceQmgr, @RequestParam String remoteQueueName) {
        return ResponseEntity.ok(crossDcService.executeQueueResolutionTest(sourceQmgr, remoteQueueName));
    }

    @PostMapping("/xmit-drain")
    @Operation(summary = "2. Transmission Queue Function Test", description = "Verifies that messages hitting an XMIT queue correctly increment depth and are immediately drained by the sender channel.")
    public ResponseEntity<Map<String, Object>> testXmitDrain(
            @RequestParam String sourceQmgr, @RequestParam String xmitQueueName) {
        return ResponseEntity.ok(crossDcService.executeXmitFunctionTest(sourceQmgr, xmitQueueName));
    }

    @PostMapping("/latency")
    @Operation(summary = "3. Cross-DC Latency Test", description = "Measures the network transit time of a synthetic message sent from NGDC and consumed at the Heritage node.")
    public ResponseEntity<Map<String, Object>> testCrossDcLatency(
            @RequestParam String sourceQmgr, @RequestParam String remoteQueueName,
            @RequestParam String targetQmgr, @RequestParam String destinationLocalQueue) {
        return ResponseEntity.ok(crossDcService.executeLatencyTest(sourceQmgr, remoteQueueName, targetQmgr, destinationLocalQueue));
    }

    @PostMapping("/load-stability")
    @Operation(summary = "4. Low-Volume Load Test", description = "Pushes a batch of messages (50 to 500) through the cross-DC routing pipe to confirm delivery stability under stress.")
    public ResponseEntity<Map<String, Object>> testLoadStability(
            @RequestParam String sourceQmgr, @RequestParam String remoteQueueName,
            @RequestParam String targetQmgr, @RequestParam String destinationLocalQueue,
            @RequestParam(defaultValue = "100") int batchSize) {
        return ResponseEntity.ok(crossDcService.executeLowVolumeLoadTest(sourceQmgr, remoteQueueName, targetQmgr, destinationLocalQueue, batchSize));
    }
}
