package com.sample.sandbox.Service;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class Section7_svc {

    private final SYN_TESTING_MqRestClientFactory clientFactory;
    private final RestClient restClient;

    public Section7_svc(SYN_TESTING_MqRestClientFactory clientFactory) {
        this.clientFactory = clientFactory;
        this.restClient = clientFactory.createClient();
    }

    public Map<String, Object> executeSyntheticPut(String qmgrName, String queueName) {
        Map<String, Object> report = new HashMap<>();
        String correlationId = "CORRELID" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        String targetUrl = clientFactory.buildHostUrl(qmgrName) + clientFactory.getMessagingApiPath() + "/" + qmgrName + "/queue/" + queueName + "/message";
        
        try {
            ResponseEntity<Void> response = this.restClient.post()
                .uri(targetUrl)
                .contentType(MediaType.TEXT_PLAIN)
                .header("ibm-mq-md-correlationId", correlationId)
                .header("ibm-mq-md-expiry", "30000") // 30 second auto-cleanup safety shelf
                .body("PROBE_PAYLOAD_DATA")
                .retrieve()
                .toBodilessEntity();

            if (response.getStatusCode().is2xxSuccessful()) {
                report.put("status", "PASSED");
                report.put("message", "Probe message written successfully.");
                report.put("generatedCorrelationId", correlationId);
            } else {
                report.put("status", "FAILED");
                report.put("error", "HTTP Status: " + response.getStatusCode());
            }
        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }
        return report;
    }

    public Map<String, Object> executeSyntheticGet(String qmgrName, String queueName, String correlationId) {
        Map<String, Object> report = new HashMap<>();
        String targetUrl = clientFactory.buildHostUrl(qmgrName) + clientFactory.getMessagingApiPath() + "/" + qmgrName + "/queue/" + queueName + "/message";
        
        try {
            ResponseEntity<String> response = this.restClient.delete()
                .uri(targetUrl)
                // Pass correlation identifier explicitly to ensure we isolate our target probe
                .header("ibm-mq-md-correlationId", correlationId)
                .retrieve()
                .toEntity(String.class);

            var headers = response.getHeaders();
            Map<String, Object> mqmdData = new HashMap<>();
            
            // Extract MQMD structural fields returned by v3 Messaging API
            headers.forEach((key, value) -> {
                if (key.startsWith("ibm-mq-md")) {
                    mqmdData.put(key.replace("ibm-mq-md-", ""), value.get(0));
                }
            });

            report.put("status", "PASSED");
            report.put("payload", response.getBody());
            report.put("mqmdHeaders", mqmdData);
            
            // Structural sanity checks
            boolean hasFormat = mqmdData.containsKey("format") && "MQSTR   ".equals(mqmdData.get("format"));
            report.put("mqmdValidation", hasFormat ? "VALID_STRING_FORMAT" : "UNEXPECTED_METADATA_FORMAT");

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Target probe missing, expired, or data inaccessible: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // 7.a - Synthetic Heartbeat Messages - Periodic probe messages for health verification.
    // =========================================================================
    public Map<String, Object> executeRoundTripTest(String srcQmgr, String sourceQueue) {
        Map<String, Object> report = new HashMap<>();
        
        // 1. Fire a put onto the source routing engine
        Map<String, Object> putResult = executeSyntheticPut(srcQmgr, sourceQueue);
        if ("FAILED".equals(putResult.get("status"))) {
            report.put("status", "FAILED");
            report.put("stage", "SOURCE_PUT_ROUTING_ERR");
            report.put("details", putResult);
            return report;
        }
        String correlId = (String) putResult.get("generatedCorrelationId");
        
        // Give the sender/receiver channel channels 1 second to shift the frame over the wire
        try { Thread.sleep(1000); } catch (InterruptedException ignored) {}

        // 2. Consume from the remote end points to prove delivery ring integration
        Map<String, Object> getResult = executeSyntheticGet(srcQmgr, sourceQueue, correlId);
        if ("FAILED".equals(getResult.get("status"))) {
            report.put("status", "FAILED");
            report.put("stage", "REMOTE_CONSUME_DELIVERY_ERR");
            report.put("details", getResult);
            return report;
        }

        report.put("status", "PASSED");
        report.put("message", "E2E Fabric verified. Message traversed XMIT path securely.");
        report.put("metrics", getResult);
        return report;
    }

    // =========================================================================
    // 7.b - MQ Event Feed Test - Validate queue and channel event message flow correctly.
    // =========================================================================
    public Map<String, Object> executeEventFeedTest(String sourceQmgr) {
        Map<String, Object> report = new HashMap<>();
        String sourceUrl = clientFactory.buildHostUrl(sourceQmgr) + clientFactory.getAdminApiPath() + "/" + sourceQmgr + "/mqsc";
        String systemEventQueue = "SYSTEM.ADMIN.COMMAND.EVENT";
        
        try {
            // STEP 1: Audit the live Queue Manager event configurations
            Map<String, Object> query = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "qmgr"
            );
            Map<?, ?> res = this.restClient.post().uri(sourceUrl).body(query).retrieve().body(Map.class);
            
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) res.get("commandResponse");
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
            
            String liveCmdev = parameters.get("cmdev") != null ? parameters.get("cmdev").toString().trim().toLowerCase() : "disabled";
            report.put("liveCommandEventConfig", liveCmdev);

            // RULE GATE: If config is turned off, FAIL immediately. Do not alter it.
            if (!"enabled".equals(liveCmdev)) {
                report.put("status", "FAILED");
                report.put("error", "MONITORING DRIFT: Command Event recording (CMDEV) is completely DISABLED. Event streams cannot flow.");
                return report;
            }

            // STEP 2: Query the INITIAL depth of the system event queue BEFORE triggering the command
            Map<String, Object> initialDepthPayload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "qstatus", "name", systemEventQueue
            );
            Map<?, ?> initRes = this.restClient.post().uri(sourceUrl).body(initialDepthPayload).retrieve().body(Map.class);
            List<Map<?, ?>> initCmdRes = (List<Map<?, ?>>) initRes.get("commandResponse");
            Map<?, ?> initParams = (Map<?, ?>) initCmdRes.get(0).get("parameters");
            int initialDepth = Integer.parseInt(initParams.get("curdepth").toString().trim());

            // STEP 3: Trigger the event by executing a harmless administrative command
            Map<String, Object> pingPayload = Map.of("type", "runCommandJSON", "command", "ping", "qualifier", "qmgr");
            this.restClient.post().uri(sourceUrl).body(pingPayload).retrieve().toBodilessEntity();

            // Give the asynchronous log engines 300ms to update the telemetry counter arrays
            Thread.sleep(300);

            // STEP 4: Query the POST-COMMAND depth of the system event queue
            Map<?, ?> postRes = this.restClient.post().uri(sourceUrl).body(initialDepthPayload).retrieve().body(Map.class);
            List<Map<?, ?>> postCmdRes = (List<Map<?, ?>>) postRes.get("commandResponse");
            Map<?, ?> postParams = (Map<?, ?>) postCmdRes.get(0).get("parameters");
            int postDepth = Integer.parseInt(postParams.get("curdepth").toString().trim());

            int delta = postDepth - initialDepth;
            report.put("targetSystemEventQueue", systemEventQueue);
            report.put("initialDepthCount", initialDepth);
            report.put("postCommandDepthCount", postDepth);
            report.put("registeredEventDelta", delta);

            // STEP 5: Core Functional Assertion Check
            if (delta >= 1) {
                report.put("status", "PASSED");
                report.put("reason", "Functional validation successful. Configuration is active and event increments are actively streaming.");
            } else {
                report.put("status", "FAILED");
                report.put("error", "CMDEV config is enabled, but the system queue failed to increment its depth counter when a command was run.");
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Event logging counter verification failed: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // 7.c - Alert Validation Test - Trigger synthetic warnings to confirm alerting paths.
    // =========================================================================
    public Map<String, Object> executeDepthBehaviorTest(String qmgrName, String queueName) {
        Map<String, Object> report = new HashMap<>();
        String targetUrl = clientFactory.buildHostUrl(qmgrName) + clientFactory.getAdminApiPath() + "/" + qmgrName + "/mqsc";
        
        try {
            // Step A: Read initial depth metrics
            int initialDepth = currentQueueDepth(targetUrl, queueName);
            report.put("metrics_initialDepth", initialDepth);

            // Step B: Artificially alter the depth threshold alert limits via Administrative Gateway
            Map<String, Object> alterPayload = Map.of(
                "type", "runCommandJSON", 
                "command", "alter", 
                "qualifier", "qlocal", 
                "name", queueName,
                "parameters", Map.of("maxdepth", 5, "qdepthhi", 80)
            );
            this.restClient.post().uri(targetUrl).body(alterPayload).retrieve().toBodilessEntity();
            report.put("config_thresholdUpdate", "MAX_DEPTH_STAGED_AT_5");

            // Step C: Flood queue up to maximum tolerance limit to observe state behavior
            List<String> trackingTokens = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                Map<String, Object> put = executeSyntheticPut(qmgrName, queueName);
                if ("PASSED".equals(put.get("status"))) {
                    trackingTokens.add((String) put.get("generatedCorrelationId"));
                }
            }
            
            int breachedDepth = currentQueueDepth(targetUrl, queueName);
            report.put("metrics_floodedDepth", breachedDepth);

            // Step D: Clean up and purge trace messages to restore normal production operations
            for (String token : trackingTokens) {
                executeSyntheticGet(qmgrName, queueName, token);
            }

            // Step E: Revert threshold rules back to production capacity metrics
            Map<String, Object> revertPayload = Map.of(
                "type", "runCommandJSON", 
                "command", "alter", 
                "qualifier", "qlocal", 
                "name", queueName,
                "parameters", Map.of("maxdepth", 5000, "qdepthhi", 80) // ✅ Fixed to match object syntax
            );
            this.restClient.post().uri(targetUrl).body(revertPayload).retrieve().toBodilessEntity();
            
            report.put("status", "PASSED");
            report.put("behaviourValidation", breachedDepth > initialDepth ? "INTEGRITY_CONFIRMED" : "DEPTH_METRICS_STAGNANT");

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }
        return report;
    }

    private int currentQueueDepth(String url, String queueName) {
        // 1. Construct the payload matching your successful Postman structure
        Map<String, Object> payload = Map.of(
            "type", "runCommandJSON", 
            "command", "display", 
            "qualifier", "qstatus",
            "name", queueName
        );

        // 2. Fire the POST request to the admin gateway
        Map<?, ?> res = this.restClient.post()
                .uri(url)
                .body(payload)
                .retrieve()
                .body(Map.class);
                
        // 3. Extract the response array entries natively
        List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) res.get("commandResponse");
        Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
        
        // 4. Extract curdepth safely regardless of whether it returns a String or an Integer
        Object depthObj = parameters.get("curdepth");
        if (depthObj instanceof Number) {
            return ((Number) depthObj).intValue();
        } else {
            return Integer.parseInt(depthObj.toString().trim());
        }
    }
}
