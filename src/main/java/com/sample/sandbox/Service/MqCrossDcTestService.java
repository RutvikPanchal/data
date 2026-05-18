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
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

@Service
public class MqCrossDcTestService {

    private final RestClient adminClient;
    private final RestClient messagingClient;
    private final RestClient messagingClient2;

    public MqCrossDcTestService() {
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
                .sslParameters(new javax.net.ssl.SSLParameters() {{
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

    // =========================================================================
    // TEST 1: REMOTE QUEUE RESOLUTION TESTS
    // =========================================================================
    public Map<String, Object> executeQueueResolutionTest(String sourceQmgr, String remoteQueueName) {
        Map<String, Object> report = new HashMap<>();
        String url = "/" + sourceQmgr + "/mqsc";
        
        try {
            Map<String, Object> payload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "queue", "name", remoteQueueName
            );
            
            Map<?, ?> res = this.adminClient.post().uri(url).body(payload).retrieve().body(Map.class);
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) res.get("commandResponse");
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");

            String qType = parameters.get("type").toString().trim();
            if (!"QREMOTE".equals(qType)) {
                report.put("status", "FAILED");
                report.put("error", "The queue targeted is a " + qType + " queue, not a REMOTE mapping configuration.");
                return report;
            }

            report.put("status", "PASSED");
            report.put("queueName", remoteQueueName);
            report.put("resolvedRemoteQueue", parameters.get("rname").toString().trim());
            report.put("resolvedRemoteQmgr", parameters.get("rqmname").toString().trim());
            report.put("xmitQueueAssigned", parameters.get("xmitq").toString().trim());
            
        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Failed to resolve target queue layout properties: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // TEST 2: TRANSMISSION QUEUE FUNCTION TESTS
    // =========================================================================
    public Map<String, Object> executeXmitFunctionTest(String sourceQmgr, String xmitQueueName) {
        Map<String, Object> report = new HashMap<>();
        String url = "/" + sourceQmgr + "/mqsc";
        
        try {
            // 1. Verify queue type is actually a local transmission queue definition
            Map<String, Object> payload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "queue", "name", xmitQueueName
            );
            Map<?, ?> res = this.adminClient.post().uri(url).body(payload).retrieve().body(Map.class);
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) res.get("commandResponse");
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");

            String usage = parameters.get("usage").toString().trim();
            if (!"XMITQ".equals(usage)) {
                report.put("status", "FAILED");
                report.put("error", "Target queue is configured for standard USAGE(NORMAL). It is not an active XMIT queue.");
                return report;
            }

            // 2. Fetch the current metrics depth data using our working qstatus snapshot pattern
            Map<String, Object> statusPayload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "qstatus", "name", xmitQueueName
            );
            Map<?, ?> statusRes = this.adminClient.post().uri(url).body(statusPayload).retrieve().body(Map.class);
            List<Map<?, ?>> statusCmdRes = (List<Map<?, ?>>) statusRes.get("commandResponse");
            Map<?, ?> statusParams = (Map<?, ?>) statusCmdRes.get(0).get("parameters");
            
            int curDepth = Integer.parseInt(statusParams.get("curdepth").toString().trim());
            int ipProcs = Integer.parseInt(statusParams.get("ipprocs").toString().trim());
            int opProcs = Integer.parseInt(statusParams.get("opprocs").toString().trim());

            report.put("currentXmitDepth", curDepth);
            report.put("activeSenderChannelsAttached", opProcs); // Channels reading from this transmission queue
            report.put("activeProducersRouting", ipProcs);

            // An open, draining XMIT queue should ideally maintain a shallow message depth
            if (curDepth > 50 && opProcs == 0) {
                report.put("status", "DEGRADED");
                report.put("analysis", "Messages are accumulating on the XMIT queue. The cross-DC sender channel might be stopped.");
            } else {
                report.put("status", "PASSED");
                report.put("analysis", "Transmission path is draining and operational.");
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // TEST 3: CROSS-DC LATENCY TEST
    // =========================================================================
    public Map<String, Object> executeLatencyTest(String srcQmgr, String remoteQDef, String targetQmgr, String destLocalQ) {
        Map<String, Object> report = new HashMap<>();
        String correlationId = "LATENCY" + UUID.randomUUID().toString().substring(0, 16).toUpperCase();
        
        long startNano = System.nanoTime();
        try {
            // 1. Put message on the source remote queue path
            this.messagingClient.post()
                .uri("/" + srcQmgr + "/queue/" + remoteQDef + "/message")
                .contentType(MediaType.TEXT_PLAIN)
                .header("ibm-mq-md-correlationId", correlationId)
                .header("ibm-mq-md-expiry", "15000") 
                .body("LATENCY_PROBE_MARKER")
                .retrieve().toEntity(Void.class);

            // 2. Poll the target destination engine directly across the network layer to consume it
            boolean discovered = false;
            long endNano = 0;
            
            // Allow up to 10 rapid consume iterations across the DC line before flagging a timeout
            for (int i = 0; i < 10; i++) {
                try {
                    ResponseEntity<String> getRes = this.messagingClient2.delete()
                        .uri("/" + targetQmgr + "/queue/" + destLocalQ + "/message")
                        .header("ibm-mq-md-correlationId", correlationId)
                        .retrieve().toEntity(String.class);

                    if (getRes.getStatusCode().is2xxSuccessful()) {
                        endNano = System.nanoTime();
                        discovered = true;
                        break;
                    }
                } catch (Exception ignored) {
                    // Message hasn't arrived across the network card yet, pause 50ms and check again
                    Thread.sleep(50);
                }
            }

            if (!discovered) {
                report.put("status", "FAILED");
                report.put("error", "Cross-DC transmission timed out. Message did not arrive on target queue within limits.");
                return report;
            }

            double latencyMs = (endNano - startNano) / 1_000_000.0;
            report.put("status", "PASSED");
            report.put("crossDcLatencyMs", latencyMs);
            report.put("latencyAssessment", latencyMs < 250.0 ? "OPTIMAL" : "HIGH_NETWORK_CONGESTION");

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // TEST 4: LOW-VOLUME LOAD TEST (ROUTING STABILITY IN BATCHES)
    // =========================================================================
    public Map<String, Object> executeLowVolumeLoadTest(String srcQmgr, String remoteQDef, String targetQmgr, String destLocalQ, int batchSize) {
        Map<String, Object> report = new HashMap<>();
        
        if (batchSize < 10 || batchSize > 500) {
            report.put("status", "FAILED");
            report.put("error", "Batch window sizes must range safely between 10 and 500 payloads.");
            return report;
        }

        List<String> activeBatchTokens = new ArrayList<>();
        int successfulPuts = 0;
        int successfulGets = 0;
        long startTime = System.currentTimeMillis();

        try {
            // 1. Flood Phase: Pump payloads sequentially through the channel gateway
            for (int i = 0; i < batchSize; i++) {
                String token = "BATCH" + i + "X" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
                try {
                    this.messagingClient.post()
                        .uri("/" + srcQmgr + "/queue/" + remoteQDef + "/message")
                        .contentType(MediaType.TEXT_PLAIN)
                        .header("ibm-mq-md-correlationId", token)
                        .body("BATCH_LOAD_STABILITY_PAYLOAD")
                        .retrieve().toEntity(Void.class);
                    
                    activeBatchTokens.add(token);
                    successfulPuts++;
                } catch (Exception ignored) {}
            }

            // Give the transmission channels 2 seconds to flush the burst pipeline frame across the datacenter link
            Thread.sleep(2000);

            // 2. Drain Phase: Pull all payloads explicitly by token from the remote end
            for (String token : activeBatchTokens) {
                try {
                    ResponseEntity<String> cleanGet = this.messagingClient.delete()
                        .uri("/" + targetQmgr + "/queue/" + destLocalQ + "/message")
                        .header("ibm-mq-md-correlationId", token)
                        .retrieve().toEntity(String.class);

                    if (cleanGet.getStatusCode().is2xxSuccessful()) {
                        successfulGets++;
                    }
                } catch (Exception ignored) {}
            }

            long totalDuration = System.currentTimeMillis() - startTime;
            report.put("metrics_batchSizeRequested", batchSize);
            report.put("metrics_successfulPuts", successfulPuts);
            report.put("metrics_successfulGets", successfulGets);
            report.put("metrics_executionTimeMs", totalDuration);
            
            double deliverySuccessRate = (successfulGets / (double) batchSize) * 100.0;
            report.put("metrics_deliverySuccessRate", deliverySuccessRate + "%");

            if (deliverySuccessRate == 100.0) {
                report.put("status", "PASSED");
                report.put("stabilitySummary", "Cross-DC data path is completely stable under structural multi-message load execution.");
            } else if (deliverySuccessRate > 90.0) {
                report.put("status", "DEGRADED");
                report.put("stabilitySummary", "Load batch processed with fractional packet loss or processing latency delays.");
            } else {
                report.put("status", "FAILED");
                report.put("stabilitySummary", "Severe message drop block or channel routing corruption detected across datacenters.");
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }
        return report;
    }
}
