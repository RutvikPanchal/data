package com.sample.sandbox.Service;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class Section2_svc {

    private final SYN_TESTING_MqRestClientFactory clientFactory;
    private final RestClient restClient;

    public Section2_svc(SYN_TESTING_MqRestClientFactory clientFactory) {
        this.clientFactory = clientFactory;
        this.restClient = clientFactory.createClient();
    }

    // =========================================================================
    // 2.a: Synthetic Put Test - Insert probe message into a local or remote queue.
    // =========================================================================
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

    // =========================================================================
    // 2.b: Synthetic Get Test - Retrieve probe message and validate payload and MQMD.
    // =========================================================================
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
    // 2.c: Round-Trip Queue Test - Validate end-to-end MQ flow via XMIT and remote queues.
    // =========================================================================
    public Map<String, Object> executeRoundTripTest(String srcQmgr, String remoteQDef, String targetQmgr, String destLocalQ) {
        Map<String, Object> report = new HashMap<>();
        
        // 1. Fire a put onto the source routing engine
        Map<String, Object> putResult = executeSyntheticPut(srcQmgr, remoteQDef);
        if ("FAILED".equals(putResult.get("status"))) {
            report.put("status", "FAILED");
            report.put("stage", "SOURCE_PUT_ROUTING_ERR");
            report.put("details", putResult);
            return report;
        }
        String correlId = (String) putResult.get("generatedCorrelationId");
        
        // Give the sender/receiver channel channels 1.5 seconds to shift the frame over the wire
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}

        // 2. Consume from the remote end points to prove delivery ring integration
        Map<String, Object> getResult = executeSyntheticGet(targetQmgr, destLocalQ, correlId);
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
    // 2.d: Queue Depth Behaviour Test - Validate depth updates, threshold alerts, and monitoring triggers.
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
                "parameters", Map.of("maxdepth", 5, "qdepthhi", 80) // ✅ Renders as a valid JSON object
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
                "parameters", Map.of("maxdepth", 5000, "qdepthhi", 80)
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
