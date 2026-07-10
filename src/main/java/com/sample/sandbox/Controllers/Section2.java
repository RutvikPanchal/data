package com.sample.sandbox.Controllers;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.sample.sandbox.Service.Section2_svc;

import java.util.Map;

// Queue-Level Synthetic Tests
@RestController
@RequestMapping("/api/test/queue")
@Tag(name = "Section 2: Queue-Level Synthetic Tests", description = "Deep-dive validation of message engine operations, metadata, and queue behaviors")
public class Section2 {

    @Autowired
    private Section2_svc section2_svc;

    // 2.a - Synthetic Put Test - Insert probe message into a local or remote queue.
    @PostMapping("/put")
    @Operation(summary = "1. Synthetic Put Test", description = "Inserts an isolated probe message with custom tracking tracking markers into a targeted local or remote queue definition.")
    public ResponseEntity<Map<String, Object>> testSyntheticPut(
            @RequestParam String qmgrName,
            @RequestParam String queueName) {
        return ResponseEntity.ok(section2_svc.executeSyntheticPut(qmgrName, queueName));
    }

    // 2.b - Synthetic Get Test - Retrieve probe message and validate payload and MQMD.
    @PostMapping("/get")
    @Operation(summary = "2. Synthetic Get Test", description = "Retrieves a probe message from a queue, matching by correlation ID, and structurally validates both the raw payload payload data and its MQMD structural headers.")
    public ResponseEntity<Map<String, Object>> testSyntheticGet(
            @RequestParam String qmgrName,
            @RequestParam String queueName,
            @RequestParam String correlationId) {
        return ResponseEntity.ok(section2_svc.executeSyntheticGet(qmgrName, queueName, correlationId));
    }

    // 2.c - Round-Trip Queue Test - Validate end-to-end MQ flow via XMIT and remote queues.
    @PostMapping("/round-trip")
    @Operation(summary = "3. Round-Trip Queue Test", description = "Pushes a message down an XMIT/Remote routing ring and orchestrates retrieval from the final remote node to prove cross-zone fabric path delivery.")
    public ResponseEntity<Map<String, Object>> testRoundTrip(
            @RequestParam String sourceQmgr,
            @RequestParam String remoteQueueDefinition,
            @RequestParam String targetQmgr,
            @RequestParam String destinationLocalQueue) {
        return ResponseEntity.ok(section2_svc.executeRoundTripTest(sourceQmgr, remoteQueueDefinition, targetQmgr, destinationLocalQueue));
    }

    // 2.d - Queue Depth Behaviour Test - Validate depth updates, threshold alerts, and monitoring triggers.
    @PostMapping("/depth-behavior")
    @Operation(summary = "4. Queue Depth Behaviour Test", description = "Synthetically shifts queue depth metrics to trigger and validate background event monitoring thresholds and tracking updates.")
    public ResponseEntity<Map<String, Object>> testDepthBehavior(
            @RequestParam String qmgrName,
            @RequestParam String queueName) {
        return ResponseEntity.ok(section2_svc.executeDepthBehaviorTest(qmgrName, queueName));
    }
}
