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
import org.springframework.web.bind.annotation.RestController;

import com.sample.sandbox.Service.MQChannelTestService;

import io.swagger.v3.oas.annotations.tags.Tag;
import tools.jackson.databind.ObjectMapper;

@RestController
@RequestMapping("/section1")
@Tag(name = "Connectivity & Channel Health Tests", description = "Endpoints for running automated synthetic health checks on MQ components")
public class Section1 {

    @Autowired
    private MQChannelTestService mqChannelTestService;

    ObjectMapper mapper = new ObjectMapper();

    @GetMapping("/1")
    public ResponseEntity<Map<String, Object>> testEndToEndConfig() {
        Map<String, Object> testReport = mqChannelTestService.runEndToEndConfigTest("QM1", "DEV.QUEUE.1");
    
        if ("PASSED".equals(testReport.get("status"))) {
            return ResponseEntity.ok(testReport);
        } else {
            return ResponseEntity.status(500).body(testReport);
        }
    }

    @GetMapping("/2")
    public ResponseEntity<Map<String, Object>> ChannelTests() {
        Map<String, Object> testReport = mqChannelTestService.runChannelTestCycle("QM1", "QM1.TO.QM2");
        
        if ("PASSED".equals(testReport.get("status"))) {
            return ResponseEntity.ok(testReport);
        } else {
            return ResponseEntity.status(500).body(testReport);
        }
    }

    @GetMapping("/3")
    public String TLSHandshakeTest() {
        return mapper.writeValueAsString(TestTlsHandshake("localhost", 1414));
    }

    @GetMapping("/4")
    public String FirewallPathValidation() {
        try {
            Socket socket = new Socket();
            InetSocketAddress address = new InetSocketAddress("localhost", 1414);
            socket.connect(address, 3000);
            socket.close();
            return "Success";
        }
        catch (SocketTimeoutException e) {
            return "FIREWALL_BLOCKED_TIMEOUT";
        }
        catch (IOException e) {
            return "PORT_CLOSED_BUT_ROUTABLE";
        }
    }

    public Map<String, Object> TestTlsHandshake(String host, int port) {
        Map<String, Object> report = new HashMap<String, Object>();
        long startTime = System.currentTimeMillis();

        try {
            SSLSocketFactory factory = (SSLSocketFactory) SSLSocketFactory.getDefault();
            try {
                SSLSocket socket = (SSLSocket) factory.createSocket();

                // This forces Java to negotiate the cryptographic handshake
                InetSocketAddress address = new InetSocketAddress(host, port);
                socket.connect(address, 3000);
                socket.startHandshake();

                // If we reach this point, TLS is configured and active on the server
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
            }
            catch(IOException e) {
                // Step 2: Catch the handshake drop and test for an unencrypted port fallback
                String errorMsg = e.getMessage() != null ? e.getMessage() : "";
                
                if (errorMsg.contains("terminated the handshake") || errorMsg.contains("connection reset") || errorMsg.contains("Handshake failed")) {
                    
                    // Run a plain TCP socket check to see if the port is simply unencrypted
                    try (Socket plainSocket = new Socket()) {
                        plainSocket.connect(new InetSocketAddress(host, port), 3000);
                        
                        // Connection succeeded without TLS! Port is alive but unencrypted.
                        report.put("status", "PASSED_WITH_INFO");
                        report.put("portType", "UNENCRYPTED_PLAIN_TEXT");
                        report.put("message", "Port is open and listening, but the MQ Server has no key repository configured. Port traffic is unencrypted.");
                        report.put("diagnostic", "Verified via automated plain TCP fallback probe.");
                        return report;
                    } catch (IOException plainEx) {
                        // The port itself is completely dead or blocked
                        report.put("status", "FAILED");
                        report.put("portType", "UNKNOWN");
                        report.put("message", "Cannot connect to the target port.");
                        report.put("error", plainEx.getMessage());
                        return report;
                    }
                }

                // Handle other general failures (e.g., DNS, Connection Refused)
                report.put("status", "FAILED");
                report.put("portType", "UNKNOWN");
                report.put("message", "Network connection failure.");
                report.put("error", e.getMessage());
                return report;
            }
        }
        catch(Exception e) {
            // If trust chain fails or handshake is rejected, it drops straight here
            report.put("code", "100");
            report.put("status", "FAILED");
            report.put("error", e.getMessage());
        }

        return report;
    }
}
