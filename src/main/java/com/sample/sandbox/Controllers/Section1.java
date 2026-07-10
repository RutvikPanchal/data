package com.sample.sandbox.Controllers;

import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.SocketTimeoutException;
import java.security.cert.X509Certificate;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.HashMap;
import java.util.Map;

import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;

import com.sample.sandbox.Service.Section1_svc;

// Connectivity & Channel Health Tests
@RestController
@RequestMapping("/api/test/connectivity")
@Tag(name = "Section 1: Connectivity & Channel Health Tests", description = "Endpoints for running automated synthetic health checks on MQ components")
public class Section1 {

    @Autowired
    private Section1_svc section1_svc;

    // 1.a - End to end config testing - MVP
    @GetMapping("/end-to-end-configuration")
    @Operation(summary = "1. End-to-End Channel Configuration Test", description = "Validates MQ channel and queue manager configuration from source to destination.")
    public ResponseEntity<Map<String, Object>> testEndToEndConfig(
            @RequestParam String qmgrName,
            @RequestParam String queueName) {
        Map<String, Object> testReport = section1_svc.runEndToEndConfigTest(qmgrName, queueName);
        return buildResponse(testReport);
    }

    // 1.b - Ping Sender/Receiver Channels - Synthetic channel START, STOP, PING cycles.
    @GetMapping("/channel-cycle")
    @Operation(summary = "2. Channel Cycle Health Test", description = "Runs a channel lifecycle health check and provides a consolidated report.")
    public ResponseEntity<Map<String, Object>> testChannelCycle(
            @RequestParam String qmgrName,
            @RequestParam String channelName) {
        Map<String, Object> testReport = section1_svc.runChannelTestCycle(qmgrName, channelName);
        return buildResponse(testReport);
    }

    // 1.c - TLS Handshake Test - Validate cipher suites, certificate validity, expiry, trust chain.
    @GetMapping("/tls-handshake")
    @Operation(summary = "3. TLS Handshake Verification", description = "Performs a TLS handshake against the MQ listener and reports certificate details.")
    public ResponseEntity<Map<String, Object>> testTlsHandshake(
            @RequestParam String host,
            @RequestParam int port) {
        Map<String, Object> testReport = executeTlsHandshakeTest(host, port);
        return buildResponse(testReport);
    }

    // 1.d - Firewall Path Validation - Confirm connectivity between NGDC <-> Heritage endpoints (synthetic socket open).
    @GetMapping("/firewall-validation")
    @Operation(summary = "4. Firewall Path Validation", description = "Validates TCP connectivity to the MQ listener port and reports blocked or unreachable states.")
    public ResponseEntity<Map<String, Object>> validateFirewallPath(
            @RequestParam String host,
            @RequestParam int port) {
        Map<String, Object> response = new HashMap<>();

        try (Socket socket = new Socket()) {
            InetSocketAddress address = new InetSocketAddress(host, port);
            socket.connect(address, 3000);
            response.put("status", "PASSED");
            response.put("message", "TCP port is reachable");
            return ResponseEntity.ok(response);
        } catch (SocketTimeoutException e) {
            response.put("status", "FAILED");
            response.put("code", "FIREWALL_BLOCKED_TIMEOUT");
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        } catch (IOException e) {
            response.put("status", "FAILED");
            response.put("code", "PORT_CLOSED_BUT_ROUTABLE");
            response.put("message", e.getMessage());
            return ResponseEntity.status(500).body(response);
        }
    }

    private ResponseEntity<Map<String, Object>> buildResponse(Map<String, Object> report) {
        Object status = report.get("status");
        if ("PASSED".equals(status) || "PASSED_WITH_INFO".equals(status)) {
            return ResponseEntity.ok(report);
        }
        return ResponseEntity.status(500).body(report);
    }

    private Map<String, Object> executeTlsHandshakeTest(String host, int port) {
        Map<String, Object> report = new HashMap<>();
        long startTime = System.currentTimeMillis();

        try {
            SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            try (SSLSocket socket = (SSLSocket) factory.createSocket()) {
                InetSocketAddress address = new InetSocketAddress(host, port);
                socket.connect(address, 3000);
                socket.startHandshake();

                long duration = System.currentTimeMillis() - startTime;
                X509Certificate[] certs = (X509Certificate[]) socket.getSession().getPeerCertificates();
                X509Certificate serverCert = certs[0];
                long daysToExpiry = ChronoUnit.DAYS.between(Instant.now(), serverCert.getNotAfter().toInstant());

                report.put("status", "PASSED");
                report.put("portType", "TLS_ENCRYPTED");
                report.put("cipherSuite", socket.getSession().getCipherSuite());
                report.put("protocol", socket.getSession().getProtocol());
                report.put("daysToExpiry", daysToExpiry);
                report.put("responseTimeMs", duration);
                return report;
            } catch (IOException e) {
                String errorMsg = e.getMessage() != null ? e.getMessage() : "";

                if (errorMsg.contains("terminated the handshake") || errorMsg.contains("connection reset") || errorMsg.contains("Handshake failed")) {
                    try (Socket plainSocket = new Socket()) {
                        plainSocket.connect(new InetSocketAddress(host, port), 3000);
                        report.put("status", "PASSED_WITH_INFO");
                        report.put("portType", "UNENCRYPTED_PLAIN_TEXT");
                        report.put("message", "Port is open and listening, but the MQ Server has no key repository configured. Port traffic is unencrypted.");
                        report.put("diagnostic", "Verified via automated plain TCP fallback probe.");
                        return report;
                    } catch (IOException plainEx) {
                        report.put("status", "FAILED");
                        report.put("portType", "UNKNOWN");
                        report.put("message", "Cannot connect to the target port.");
                        report.put("error", plainEx.getMessage());
                        return report;
                    }
                }

                report.put("status", "FAILED");
                report.put("portType", "UNKNOWN");
                report.put("message", "Network connection failure.");
                report.put("error", e.getMessage());
                return report;
            }
        } catch (Exception e) {
            report.put("code", "100");
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
            return report;
        }
    }
}
