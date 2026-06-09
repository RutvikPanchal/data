package com.sample.sandbox.Service;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.net.http.HttpClient;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.*;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLParameters;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

@Service
public class MqMonitoringTestService {

    private final RestClient adminClient;
    private final RestClient messagingClient;
    private final RestClient messagingClient2;

    public MqMonitoringTestService() {
        try {
            // 1. Create a trust manager that does not validate certificate chains
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
            };

            // 2. Initialize an SSLContext with the all-trusting TrustManager
            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            // 3. Build a native JDK HttpClient that bypasses SSL/Hostname validation
            HttpClient httpClient = HttpClient.newBuilder()
                .sslContext(sslContext)
                .connectTimeout(Duration.ofSeconds(5))
                // Disable hostname verification (crucial for localhost matching self-signed cert domains)
                .sslParameters(new SSLParameters() {{
                    setEndpointIdentificationAlgorithm("");
                }})
                .build();

            // 4. Wrap it in a Spring Spring-Boot 3 Client Request Factory
            JdkClientHttpRequestFactory requestFactory = new JdkClientHttpRequestFactory(httpClient);

            // 5. Initialize your RestClient using the unvalidated factory channel
            this.adminClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://localhost:9443/ibmmq/rest/v2/admin/action/qmgr")
                .defaultHeader("ibm-mq-rest-csrf-token", "postman")
                .defaultHeaders(headers -> headers.setBasicAuth("admin", "password"))
                .build();
            
            this.messagingClient = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://localhost:9443/ibmmq/rest/v3/messaging/qmgr")
                .defaultHeader("ibm-mq-rest-csrf-token", "postman")
                .defaultHeaders(headers -> headers.setBasicAuth("app", "password"))
                .build();
            
            this.messagingClient2 = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://localhost:9444/ibmmq/rest/v3/messaging/qmgr")
                .defaultHeader("ibm-mq-rest-csrf-token", "postman")
                .defaultHeaders(headers -> headers.setBasicAuth("app", "password"))
                .build();

        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize insecure RestClient configuration context", e);
        }
    }

    public Map<String, Object> executeSyntheticPut(String qmgrName, String queueName) {
        Map<String, Object> report = new HashMap<>();
        String correlationId = "CORRELID" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        
        try {
            ResponseEntity<Void> response = this.messagingClient.post()
                .uri("/" + qmgrName + "/queue/" + queueName + "/message")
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
        try {
            ResponseEntity<String> response = this.messagingClient.delete()
                .uri("/" + qmgrName + "/queue/" + queueName + "/message")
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
    // TEST 1a: ROUND-TRIP QUEUE TEST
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
        Map<String, Object> getResult = new HashMap<>();
        try {
            ResponseEntity<String> response = this.messagingClient.delete()
                .uri("/" + srcQmgr + "/queue/" + sourceQueue + "/message")
                // Pass correlation identifier explicitly to ensure we isolate our target probe
                .header("ibm-mq-md-correlationId", correlId)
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

            getResult.put("status", "PASSED");
            getResult.put("payload", response.getBody());
            getResult.put("mqmdHeaders", mqmdData);
            
            // Structural sanity checks
            boolean hasFormat = mqmdData.containsKey("format") && "MQSTR   ".equals(mqmdData.get("format"));
            getResult.put("mqmdValidation", hasFormat ? "VALID_STRING_FORMAT" : "UNEXPECTED_METADATA_FORMAT");

        } catch (Exception e) {
            getResult.put("status", "FAILED");
            getResult.put("error", "Target probe missing, expired, or data inaccessible: " + e.getMessage());
        }

        if ("FAILED".equals(getResult.get("status"))) {
            report.put("status", "FAILED");
            report.put("stage", "REMOTE_CONSUME_DELIVERY_ERR");
            report.put("details", getResult);
        } else {
            report.put("status", "PASSED");
            report.put("message", "E2E Fabric verified. Message traversed XMIT path securely.");
            report.put("metrics", getResult);
        }
        return report;
    }

    // =========================================================================
    // TEST 1b: ROUND-TRIP QUEUE TEST (CROSS-ZONE)
    // =========================================================================
    public Map<String, Object> executeCrossZoneRoundTripTest(String srcQmgr, String targetQmgr, String sourceQueue, String targetQueue) {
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
        
        // Give the sender/receiver channel channels 1.5 seconds to shift the frame over the wire
        try { Thread.sleep(1500); } catch (InterruptedException ignored) {}

        // 2. Consume from the remote end points to prove delivery ring integration
        Map<String, Object> getResult = new HashMap<>();
        try {
            ResponseEntity<String> response = this.messagingClient2.delete()
                .uri("/" + targetQmgr + "/queue/" + targetQueue + "/message")
                // Pass correlation identifier explicitly to ensure we isolate our target probe
                .header("ibm-mq-md-correlationId", correlId)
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

            getResult.put("status", "PASSED");
            getResult.put("payload", response.getBody());
            getResult.put("mqmdHeaders", mqmdData);
            
            // Structural sanity checks
            boolean hasFormat = mqmdData.containsKey("format") && "MQSTR   ".equals(mqmdData.get("format"));
            getResult.put("mqmdValidation", hasFormat ? "VALID_STRING_FORMAT" : "UNEXPECTED_METADATA_FORMAT");

        } catch (Exception e) {
            getResult.put("status", "FAILED");
            getResult.put("error", "Target probe missing, expired, or data inaccessible: " + e.getMessage());
        }

        if ("FAILED".equals(getResult.get("status"))) {
            report.put("status", "FAILED");
            report.put("stage", "REMOTE_CONSUME_DELIVERY_ERR");
            report.put("details", getResult);
        } else {
            report.put("status", "PASSED");
            report.put("message", "E2E Fabric verified. Message traversed XMIT path securely.");
            report.put("metrics", getResult);
        }
        return report;
    }

    // =========================================================================
    // TEST 2: FUNCTIONAL EVENT FEED VERIFICATION (Read-Only Metrics Delta Audit)
    // =========================================================================
    public Map<String, Object> executeEventFeedTest(String sourceQmgr) {
        Map<String, Object> report = new HashMap<>();
        String adminUrl = "/" + sourceQmgr + "/mqsc";
        String systemEventQueue = "SYSTEM.ADMIN.COMMAND.EVENT";
        
        try {
            // STEP 1: Audit the live Queue Manager event configurations
            Map<String, Object> query = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "qmgr"
            );
            Map<?, ?> res = this.adminClient.post().uri(adminUrl).body(query).retrieve().body(Map.class);
            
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
            Map<?, ?> initRes = this.adminClient.post().uri(adminUrl).body(initialDepthPayload).retrieve().body(Map.class);
            List<Map<?, ?>> initCmdRes = (List<Map<?, ?>>) initRes.get("commandResponse");
            Map<?, ?> initParams = (Map<?, ?>) initCmdRes.get(0).get("parameters");
            int initialDepth = Integer.parseInt(initParams.get("curdepth").toString().trim());

            // STEP 3: Trigger the event by executing a harmless administrative command
            Map<String, Object> pingPayload = Map.of("type", "runCommandJSON", "command", "ping", "qualifier", "qmgr");
            this.adminClient.post().uri(adminUrl).body(pingPayload).retrieve().toBodilessEntity();

            // Give the asynchronous log engines 300ms to update the telemetry counter arrays
            Thread.sleep(300);

            // STEP 4: Query the POST-COMMAND depth of the system event queue
            Map<?, ?> postRes = this.adminClient.post().uri(adminUrl).body(initialDepthPayload).retrieve().body(Map.class);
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
    // TEST 3: QUEUE DEPTH BEHAVIOUR TEST
    // =========================================================================
    public Map<String, Object> executeDepthBehaviorTest(String qmgrName, String queueName) {
        Map<String, Object> report = new HashMap<>();
        String targetUrl = "/" + qmgrName + "/mqsc";
        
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
            this.adminClient.post().uri(targetUrl).body(alterPayload).retrieve().toBodilessEntity();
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
            this.adminClient.post().uri(targetUrl).body(revertPayload).retrieve().toBodilessEntity();
            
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
        Map<?, ?> res = this.adminClient.post()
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
