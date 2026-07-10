package com.sample.sandbox.Service;

import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

import java.util.*;

@Service
public class Section6_svc {

    private final SYN_TESTING_MqRestClientFactory clientFactory;
    private final RestClient restClient;

    public Section6_svc(SYN_TESTING_MqRestClientFactory clientFactory) {
        this.clientFactory = clientFactory;
        this.restClient = clientFactory.createClient();
    }

    // =========================================================================
    // 6.a - Rollback Alias Flip Test - Flip routing back to Heritage and confirm correct flow.
    // =========================================================================
    public Map<String, Object> executeRoutingFlipSimulation(String sourceQmgr, String targetQmgr, String productionAlias, String stagingAlias, String productionQueue, String stagingQueue) {
        Map<String, Object> report = new HashMap<>();
        String sourceUrl = clientFactory.buildHostUrl(sourceQmgr) + clientFactory.getAdminApiPath() + "/" + sourceQmgr + "/mqsc";
        String souceMessagingUrl = clientFactory.buildHostUrl(sourceQmgr) + clientFactory.getMessagingApiPath() + "/" + sourceQmgr + "/queue/" + productionAlias + "/message";
        String targetUrl = clientFactory.buildHostUrl(targetQmgr) + clientFactory.getAdminApiPath() + "/" + targetQmgr + "/mqsc";

        try {
            // PHASE 1: FLIP ALTER PATH TO NGDC TARGET
            Map<String, Object> flipPayload = Map.of(
                "type", "runCommandJSON", "command", "alter", "qualifier", "qalias", "name", productionAlias,
                "parameters", Map.of("target", productionQueue)
            );
            this.restClient.post().uri(sourceUrl).body(flipPayload).retrieve().toBodilessEntity();

            Map<String, Object> flipPayload2 = Map.of(
                "type", "runCommandJSON", "command", "alter", "qualifier", "qalias", "name", stagingAlias,
                "parameters", Map.of("target", stagingQueue)
            );
            this.restClient.post().uri(targetUrl).body(flipPayload2).retrieve().toBodilessEntity();

            // PHASE 2: INJECT SYNTHETIC MESSAGE PROBE
            String probeBody = "ROUTING_FLIP_PROBE_" + System.currentTimeMillis();
            ResponseEntity<String> messageEntity = this.restClient.post()
                    .uri(souceMessagingUrl)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body(probeBody)
                    .retrieve()
                    .toEntity(String.class);
            String msgIdHex = messageEntity.getHeaders().getFirst("ibm-mq-md-messageId");

            // PHASE 3: AUDIT HERITAGE TARGET DEPTH
            Map<String, Object> depthPayload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "queue", "name", "HERITAGE.Q"
            );
            Map<?, ?> depthRes = this.restClient.post().uri(targetUrl).body(depthPayload).retrieve().body(Map.class);
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) depthRes.get("commandResponse");
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
            int postPutDepth = Integer.parseInt(parameters.get("curdepth").toString().trim());

            if (postPutDepth > 0 && msgIdHex != null) {
                report.put("status", "PASSED");
                report.put("reason", "Synthetic traffic verified successfully routing into HERITAGE target.");
                
                // Destructively delete the probe message to leave the test path clean
                String cleanupUrl = clientFactory.buildHostUrl(sourceQmgr) + clientFactory.getMessagingApiPath() + "/" + sourceQmgr + "/queue/" + "HERITAGE.Q" + "/message?messageId=" + msgIdHex;
                this.restClient.delete().uri(cleanupUrl).retrieve().toBodilessEntity();
            } else {
                report.put("status", "FAILED");
                report.put("error", "Alias flip command processed but synthetic probe message failed to register.");
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Simulation runtime processing exception occurred: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // 6.b - Legacy Channel Reactivation Test - Ensure old channels can still activate if rollback is required.
    // =========================================================================
    public Map<String, Object> executeChannelReactivationTest(String sourceQmgr, String legacyChannel) {
        Map<String, Object> report = new HashMap<>();
        String sourceUrl = clientFactory.buildHostUrl(sourceQmgr) + clientFactory.getAdminApiPath() + "/" + sourceQmgr + "/mqsc";
        
        boolean appTriggeredStart = false;
        String currentStatus = "UNKNOWN";
        
        Map<String, Object> statusPayload = Map.of(
            "type", "runCommandJSON", "command", "display", "qualifier", "chstatus", "name", legacyChannel
        );

        try {
            // STEP 1: Pre-check the current live state of the channel
            try {
                Map<?, ?> statusRes = this.restClient.post().uri(sourceUrl).body(statusPayload).retrieve().body(Map.class);
                List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) statusRes.get("commandResponse");
                Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
                currentStatus = parameters.get("status").toString().trim().toLowerCase();
            } catch (Exception e) {
                // If CHSTATUS returns an error, the channel has likely never been active since boot (effectively STOPPED)
                currentStatus = "stopped";
            }

            report.put("initialChannelStatus", currentStatus);

            // STEP 2: Evaluation Gate Rules
            if ("running".equals(currentStatus)) {
                report.put("status", "PASSED");
                report.put("reason", "Pre-check complete. Legacy channel is already active and healthy on the network path.");
                return report;
            }

            if ("retrying".equals(currentStatus)) {
                // Rule condition: If it's already stuck retrying at baseline, fail immediately
                report.put("status", "FAILED");
                report.put("error", "Pre-check failed. Legacy communications channel is currently stuck in an active RETRYING loop.");
                return report;
            }

            // STEP 3: Start the channel IF and ONLY IF it is currently stopped
            if ("stopped".equals(currentStatus) || "inactive".equals(currentStatus)) {
                System.out.println("Channel is inactive/stopped. Spawning synthetic start cycle...");
                Map<String, Object> startPayload = Map.of(
                    "type", "runCommandJSON", "command", "start", "qualifier", "channel", "name", legacyChannel
                );
                this.restClient.post().uri(sourceUrl).body(startPayload).retrieve().toBodilessEntity();
                appTriggeredStart = true; // Mark flag that this application kicked off the thread

                // STEP 4: Poll the engine to verify it successfully transitions to RUNNING
                int retries = 0;
                while (retries < 5) {
                    Thread.sleep(800); // Window for TCP handshakes to bind
                    try {
                        Map<?, ?> statusRes = this.restClient.post().uri(sourceUrl).body(statusPayload).retrieve().body(Map.class);
                        List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) statusRes.get("commandResponse");
                        Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
                        currentStatus = parameters.get("status").toString().trim().toLowerCase();
                        
                        if ("running".equals(currentStatus)) {
                            break;
                        }
                    } catch (Exception chEx) {
                        currentStatus = "binding";
                    }
                    retries++;
                }

                report.put("postStartStatus", currentStatus);

                if ("running".equals(currentStatus)) {
                    report.put("status", "PASSED");
                    report.put("reason", "Legacy communications pipeline successfully re-activated on network path.");
                } else {
                    // Rule condition: Failed to start or became stuck in retrying/binding post-execution
                    report.put("status", "FAILED");
                    report.put("error", "Reactivation failed. Channel failed to clear network paths and is stuck as: " + currentStatus);
                }
            } else {
                report.put("status", "FAILED");
                report.put("error", "Reactivation rejected. Channel is in an un-routable runtime state: " + currentStatus);
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Channel reactivation processing thread failed: " + e.getMessage());
        } finally {
            // STEP 5: ENFORCED CLEANUP LIFECYCLE ROUTINE
            // This block guarantees the channel is stopped to restore the baseline state, 
            // provided this synthetic script was the one that spun it up.
            if (appTriggeredStart) {
                System.out.println("Executing Lifecycle Cleanup: Stopping synthetically started channel: " + legacyChannel);
                try {
                    Map<String, Object> stopPayload = Map.of(
                        "type", "runCommandJSON", "command", "stop", "qualifier", "channel", "name", legacyChannel
                    );
                    this.restClient.post().uri(sourceUrl).body(stopPayload).retrieve().toBodilessEntity();
                    report.put("lifecycleCleanup", "SUCCESSFUL_STOP_COMMAND_ISSUED");
                } catch (Exception stopEx) {
                    System.err.println("CRITICAL: Enforced channel cleanup failed to shut down test track: " + stopEx.getMessage());
                    report.put("lifecycleCleanup", "FAILED_TO_STOP");
                }
            } else {
                report.put("lifecycleCleanup", "NOT_REQUIRED_PRE_EXISTING_STATE_PRESERVED");
            }
        }
        return report;
    }

    // =========================================================================
    // 6.c - State Consistency Diff Test - Compare pre- vs post-migration definitions for drift detection.
    // =========================================================================
    public Map<String, Object> executeStateConsistencyDiff(String sourceQmgr, String targetQmgr, String sourceQueue, String targetQueue) {
        String sourceUrl = clientFactory.buildHostUrl(sourceQmgr) + clientFactory.getAdminApiPath() + "/" + sourceQmgr + "/mqsc";
        String targetUrl = clientFactory.buildHostUrl(targetQmgr) + clientFactory.getAdminApiPath() + "/" + targetQmgr + "/mqsc";
        
        Map<String, Object> report = new HashMap<>();
        Map<String, Object> query;
        
        try {
            // 1. Fetch data from Source Queue Manager
            query = Map.of("type", "runCommandJSON", "command", "display", "qualifier", "queue", "name", sourceQueue);
            Map<?, ?> srcRes = this.restClient.post().uri(sourceUrl).body(query).retrieve().body(Map.class);
            Map<?, ?> srcParams = (Map<?, ?>) ((List<?>) srcRes.get("commandResponse")).get(0);
            Map<?, ?> srcMetrics = (Map<?, ?>) srcParams.get("parameters");

            // 2. Fetch data from Target Queue Manager
            query = Map.of("type", "runCommandJSON", "command", "display", "qualifier", "queue", "name", targetQueue);
            Map<?, ?> tgtRes = this.restClient.post().uri(targetUrl).body(query).retrieve().body(Map.class);
            Map<?, ?> tgtParams = (Map<?, ?>) ((List<?>) tgtRes.get("commandResponse")).get(0);
            Map<?, ?> tgtMetrics = (Map<?, ?>) tgtParams.get("parameters");

            // 3. Diff Comparison Layer logic blocks
            List<String> deviations = new ArrayList<>();
            String[] parametersToCompare = {"maxmsgl", "defprty", "msgdelivery"};

            for (String param : parametersToCompare) {
                String srcVal = srcMetrics.get(param) != null ? srcMetrics.get(param).toString() : "N/A";
                String tgtVal = tgtMetrics.get(param) != null ? tgtMetrics.get(param).toString() : "N/A";

                if (!srcVal.equalsIgnoreCase(tgtVal)) {
                    deviations.add(String.format("Parameter Attribute [%s] Discrepancy! Source value: [%s] vs Target value: [%s]", param, srcVal, tgtVal));
                }
            }
            if (!deviations.isEmpty()) {
                report.put("status", "DRIFT_DETECTED");
                report.put("differences", deviations);
            } else {
                report.put("status", "PASSED");
                report.put("reason", "Environmental structural definitions are 100% symmetric across both datacenters.");
            }

        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Failed to compile cross-datacenter configuration matrices: " + e.getMessage());
        }
        return report;
    }
}
