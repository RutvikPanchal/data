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
public class MqAliasTestingService {

    private final RestClient adminClient;
    private final RestClient adminClient2;
    private final RestClient messagingClient;
    private final RestClient messagingClient2;

    public MqAliasTestingService() {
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
            
            this.adminClient2 = RestClient.builder()
                .requestFactory(requestFactory)
                .baseUrl("https://localhost:9444/ibmmq/rest/v2/admin/action/qmgr")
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
    // TEST 1: ALIAS RESOLUTION TEST
    // =========================================================================
    public Map<String, Object> executeAliasResolutionTest(String sourceQmgr, String aliasQueueName, String expectedTarget) {
        Map<String, Object> report = new HashMap<>();
        String url = "/" + sourceQmgr + "/mqsc";
        
        try {
            Map<String, Object> payload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "qalias", "name", aliasQueueName
            );
            
            Map<?, ?> res = this.adminClient.post().uri(url).body(payload).retrieve().body(Map.class);
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) res.get("commandResponse");
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");

            String actualBaseQueue = parameters.get("target").toString().trim();
            String putStatus = parameters.get("put").toString().trim();
            String getStatus = parameters.get("get").toString().trim();

            report.put("aliasQueue", aliasQueueName);
            report.put("actualResolvedTarget", actualBaseQueue);
            report.put("putConfiguration", putStatus);
            report.put("getConfiguration", getStatus);

            if (!actualBaseQueue.equalsIgnoreCase(expectedTarget)) {
                report.put("status", "FAILED");
                report.put("error", String.format("Routing Drift! Expected pointing to '%s' but found '%s'", expectedTarget, actualBaseQueue));
            } else if (!"enabled".equalsIgnoreCase(putStatus) || !"enabled".equalsIgnoreCase(getStatus)) {
                report.put("status", "FAILED");
                report.put("error", "Traffic inhibited. Put or Get attributes are set to DISABLED on the server.");
            } else {
                report.put("status", "PASSED");
            }
            
        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Failed to resolve target alias topology properties: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // TEST 2: ROUTING FLIP SIMULATION
    // =========================================================================
    public Map<String, Object> executeRoutingFlipSimulation(String sourceQmgr, String targetQmgr, String productionAlias, String stagingAlias, String productionQueue, String stagingQueue) {
        Map<String, Object> report = new HashMap<>();
        String mqscUrl = "/" + sourceQmgr + "/mqsc";
        boolean flipExecuted = false;

        try {
            // PHASE 1: FLIP ALTER PATH TO NGDC TARGET
            Map<String, Object> flipPayload = Map.of(
                "type", "runCommandJSON", "command", "alter", "qualifier", "qalias", "name", productionAlias,
                "parameters", Map.of("target", stagingQueue)
            );
            this.adminClient.post().uri(mqscUrl).body(flipPayload).retrieve().toBodilessEntity();

            Map<String, Object> flipPayload2 = Map.of(
                "type", "runCommandJSON", "command", "alter", "qualifier", "qalias", "name", stagingAlias,
                "parameters", Map.of("target", productionQueue)
            );
            this.adminClient.post().uri(mqscUrl).body(flipPayload2).retrieve().toBodilessEntity();
            flipExecuted = true;

            // PHASE 2: INJECT SYNTHETIC MESSAGE PROBE
            String messagingUrl = "/" + sourceQmgr + "/queue/" + productionAlias + "/message";
            String probeBody = "ROUTING_FLIP_PROBE_" + System.currentTimeMillis();
            
            ResponseEntity<String> messageEntity = this.messagingClient.post()
                    .uri(messagingUrl)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(probeBody)
                    .retrieve()
                    .toEntity(String.class);

            String msgIdHex = messageEntity.getHeaders().getFirst("ibm-mq-md-messageId");

            // PHASE 3: AUDIT NGDC TARGET DEPTH
            mqscUrl = "/" + targetQmgr + "/mqsc";
            Map<String, Object> depthPayload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "queue", "name", "NGDC.LANDING.Q"
            );
            Map<?, ?> depthRes = this.adminClient2.post().uri(mqscUrl).body(depthPayload).retrieve().body(Map.class);
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) depthRes.get("commandResponse");
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
            int postPutDepth = Integer.parseInt(parameters.get("curdepth").toString().trim());

            if (postPutDepth > 0 && msgIdHex != null) {
                report.put("status", "PASSED");
                report.put("reason", "Synthetic traffic verified successfully routing into NGDC target.");
                
                // Destructively delete the probe message to leave the test path clean
                String cleanupUrl = "/" + targetQmgr + "/queue/" + "NGDC.LANDING.Q" + "/message?messageId=" + msgIdHex;
                this.messagingClient2.delete().uri(cleanupUrl).retrieve().toBodilessEntity();
            } else {
                report.put("status", "FAILED");
                report.put("error", "Alias flip command processed but synthetic probe message failed to register.");
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Simulation runtime processing exception occurred: " + e.getMessage());
        } finally {
            // PHASE 4: ENFORCED ARCHITECTURAL ROLLBACK CONSTRAINTS
            if (flipExecuted) {
                try {
                    mqscUrl = "/" + sourceQmgr + "/mqsc";
                    Map<String, Object> rollbackPayload = Map.of(
                        "type", "runCommandJSON", "command", "alter", "qualifier", "qalias", "name", productionAlias,
                        "parameters", Map.of("target", productionQueue)
                    );
                    this.adminClient.post().uri(mqscUrl).body(rollbackPayload).retrieve().toBodilessEntity();

                    Map<String, Object> rollbackPayload2 = Map.of(
                        "type", "runCommandJSON", "command", "alter", "qualifier", "qalias", "name", stagingAlias,
                        "parameters", Map.of("target", stagingQueue)
                    );
                    this.adminClient.post().uri(mqscUrl).body(rollbackPayload2).retrieve().toBodilessEntity();

                    report.put("rollbackStatus", "SUCCESSFUL");
                } catch (Exception ex) {
                    report.put("status", "CRITICAL_ALERT");
                    report.put("rollbackStatus", "FAILED");
                    report.put("criticalError", "Engine failed to reset pathway back to baseline! Ingress alias stuck pointing to NGDC: " + ex.getMessage());
                }
            } else {
                report.put("rollbackStatus", "NOT_REQUIRED");
            }
        }
        return report;
    }

    // =========================================================================
    // TEST 3: BLUE/GREEN ALIAS TEST
    // =========================================================================
    public Map<String, Object> executeBlueGreenTest(String sourceQmgr, String blueAlias, String greenAlias, String expectedBlueBase, String expectedGreenBase) {
        Map<String, Object> report = new HashMap<>();
        String url = "/" + sourceQmgr + "/mqsc";
        try {
            // 1. Fetch Blue Track Parameters Properties
            Map<String, Object> bluePayload = Map.of("type", "runCommandJSON", "command", "display", "qualifier", "qalias", "name", blueAlias);
            Map<?, ?> blueRes = this.adminClient.post().uri(url).body(bluePayload).retrieve().body(Map.class);
            List<Map<?, ?>> bCmdRes = (List<Map<?, ?>>) blueRes.get("commandResponse");
            Map<?, ?> bParams = (Map<?, ?>) bCmdRes.get(0).get("parameters");

            // 2. Fetch Green Track Parameters Properties Map
            Map<String, Object> greenPayload = Map.of("type", "runCommandJSON", "command", "display", "qualifier", "qalias", "name", greenAlias);
            Map<?, ?> greenRes = this.adminClient.post().uri(url).body(greenPayload).retrieve().body(Map.class);
            List<Map<?, ?>> gCmdRes = (List<Map<?, ?>>) greenRes.get("commandResponse");
            Map<?, ?> gParams = (Map<?, ?>) gCmdRes.get(0).get("parameters");

            String actualBlueBase = bParams.get("target").toString().trim();
            String actualGreenBase = gParams.get("target").toString().trim();
            report.put("blueRouteActualTarget", actualBlueBase);
            report.put("greenRouteActualTarget", actualGreenBase);
            
            // Assertions Check Layer Block
            if (!actualBlueBase.equalsIgnoreCase(expectedBlueBase) || !actualGreenBase.equalsIgnoreCase(expectedGreenBase)) {
                report.put("status", "FAILED");
                report.put("error", "Critical configuration leak! Blue or Green pathways are misaligned with architectural maps.");
            } else if (!"enabled".equalsIgnoreCase(bParams.get("put").toString()) || !"enabled".equalsIgnoreCase(gParams.get("put").toString())) {
                report.put("status", "FAILED");
                report.put("error", "Environmental Asymmetry detected! One of the cross-datacenter production lines has PUT traffic disabled.");
            } else {
                report.put("status", "PASSED");
            }
        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Failed to compile Blue/Green configuration telemetry records: " + e.getMessage());
        }
        return report;
    }
}
