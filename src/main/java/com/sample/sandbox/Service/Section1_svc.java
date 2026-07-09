package com.sample.sandbox.Service;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@Service
public class Section1_svc {

    private final RestClient restClient;
    private final RestClient messagingRestClient;

    public Section1_svc(MqRestClientFactory clientFactory) {
        this.restClient = clientFactory.createAdminClient("https://localhost:9443/ibmmq/rest/v2/admin/action/qmgr");
        this.messagingRestClient = clientFactory.createMessagingClient("https://localhost:9443/ibmmq/rest/v3/messaging/qmgr");
    }

    public Map<String, Object> runChannelTestCycle(String qmgrName, String channelName) {
        Map<String, Object> report = new HashMap<>();
        String targetUrl = "/" + qmgrName + "/mqsc";

        try {
            // Step A: Issue STOP Channel command
            Map<String, Object> stopPayload = Map.of(
                "type", "runCommandJSON", "command", "stop", "qualifier", "channel", "name", channelName
            );
            executeMqscRequest(targetUrl, stopPayload);
            report.put("step1_stopChannel", "COMMAND_ISSUED");

            // Step C: Issue PING Channel command (Network Handshake)
            Map<String, Object> pingPayload = Map.of(
                "type", "runCommandJSON", "command", "ping", "qualifier", "channel", "name", channelName
            );
            Map<String, Object> pingResponse = executeMqscRequest(targetUrl, pingPayload);
            
            // Check for MQ errors inside the 200 OK wrapper array
            if (hasMqErrors(pingResponse)) {
                report.put("status", "FAILED");
                report.put("error", "Ping failed. " + extractMqError(pingResponse));
                restartChannel(targetUrl, channelName);
                return report;
            }
            report.put("step3_channelPing", "SUCCESS");

            // Step D: Restart channel to restore production application data flows
            restartChannel(targetUrl, channelName);
            report.put("step4_restoreState", "STARTED");
            
            report.put("status", "PASSED");
            report.put("message", "Channel successfully cycled and verified across the network.");

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }

        return report;
    }

    private void restartChannel(String url, String channelName) {
        Map<String, Object> startPayload = Map.of(
            "type", "runCommandJSON", "command", "start", "qualifier", "channel", "name", channelName
        );
        executeMqscRequest(url, startPayload);
    }

    // Natively returns a Map without requiring .block()
    private Map<String, Object> executeMqscRequest(String url, Map<String, Object> payload) {
        return this.restClient.post()
                .uri(url)
                .contentType(MediaType.APPLICATION_JSON)
                .body(payload)
                .retrieve()
                .body(Map.class);
    }

    private boolean hasMqErrors(Map<String, Object> response) {
        Integer overallCompletionCode = (Integer) response.get("overallCompletionCode");
        return overallCompletionCode != null && overallCompletionCode == 2;
    }

    private String extractMqError(Map<String, Object> response) {
        try {
            List<Map<String, Object>> cmdRes = (List<Map<String, Object>>) response.get("commandResponse");
            List<String> messages = (List<String>) cmdRes.get(0).get("message");
            return messages.get(0);
        } catch (Exception e) {
            return "Unknown IBM MQ operational fault code returned.";
        }
    }

    public Map<String, Object> runEndToEndConfigTest(String qmgrName, String queueName) {
        Map<String, Object> report = new HashMap<>();
        
        // Generate a unique token identifier to make sure we don't accidentally match an old stale message
        String syntheticPayload = "SYNTHETIC_TEST_" + UUID.randomUUID().toString().substring(0, 8);
        String targetPath = "/" + qmgrName + "/queue/" + queueName + "/message";
        
        long startTime = System.currentTimeMillis();

        try {
            // Step A: Put Message (Acts as Producer)
            ResponseEntity<Void> postResponse = this.messagingRestClient.post()
                    .uri(targetPath)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(syntheticPayload)
                    .retrieve()
                    .toBodilessEntity(); // Returns 201 Created on success
            
            if (!postResponse.getStatusCode().is2xxSuccessful()) {
                report.put("status", "FAILED");
                report.put("error", "Producer failed to write payload to queue. Status: " + postResponse.getStatusCode());
                return report;
            }
            report.put("step1_produceMessage", "SUCCESS");

            // Step B: Get & Delete Message (Acts as Consumer)
            ResponseEntity<String> deleteResponse = this.messagingRestClient.delete()
                    .uri(targetPath)
                    .retrieve()
                    .toEntity(String.class); // Fetches payload text data back
            
            long duration = System.currentTimeMillis() - startTime;
            report.put("responseTimeMs", duration);

            if (!deleteResponse.getStatusCode().is2xxSuccessful()) {
                report.put("status", "FAILED");
                report.put("error", "Consumer failed to read payload from queue. Status: " + deleteResponse.getStatusCode());
                return report;
            }
            
            String consumedPayload = deleteResponse.getBody();
            report.put("step2_consumeMessage", "SUCCESS");

            // Step C: Verify Payload Matching Integrity
            if (syntheticPayload.equals(consumedPayload)) {
                report.put("status", "PASSED");
                report.put("message", "E2E engine check completed. Data payload matched integrity checks exactly.");
                report.put("payloadVerified", consumedPayload);
            } else {
                report.put("status", "FAILED");
                report.put("error", "Payload data corruption detected! Sent: " + syntheticPayload + " but Received: " + consumedPayload);
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Exception thrown during engine operations: " + e.getMessage());
        }

        return report;
    }
}
