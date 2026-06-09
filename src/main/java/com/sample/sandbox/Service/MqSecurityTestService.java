package com.sample.sandbox.Service;

import org.springframework.http.MediaType;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;

import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;
import java.util.*;

import javax.net.ssl.SSLContext;
import javax.net.ssl.SSLSession;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;

@Service
public class MqSecurityTestService {

    private final RestClient adminClient;
    private final RestClient messagingClient;

    public MqSecurityTestService() {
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

        } catch (Exception e) {
            throw new RuntimeException("Failed to initialize insecure RestClient configuration context", e);
        }
    }

    // =========================================================================
    // TEST 1: CHLAUTH MAPPING DRIFT TEST (Configuration Auditor)
    // =========================================================================
    public Map<String, Object> executeChlauthDriftTest(
            String sourceQmgr, 
            String channelName, 
            String expectedUserSrc, 
            String expectedMcaUser, 
            String expectedAddressMap) {
            
        Map<String, Object> report = new HashMap<>();
        String url = "/" + sourceQmgr + "/mqsc";
        
        try {
            // 1. Query the live active runtime rules guarding the channel profile
            Map<String, Object> payload = Map.of(
                "type", "runCommandJSON", "command", "display", "qualifier", "chlauth", "name", channelName
            );
            
            Map<?, ?> res = this.adminClient.post().uri(url).body(payload).retrieve().body(Map.class);
            List<Map<?, ?>> cmdRes = (List<Map<?, ?>>) res.get("commandResponse");
            
            if (cmdRes.isEmpty()) {
                report.put("status", "FAILED");
                report.put("error", "SECURITY RISK: No live CHLAUTH rules found on server for: " + channelName);
                return report;
            }

            // 2. Extract live parameters tree metadata fields
            Map<?, ?> parameters = (Map<?, ?>) cmdRes.get(0).get("parameters");
            String liveUserSrc = parameters.get("usersrc") != null ? parameters.get("usersrc").toString().trim() : "";
            String liveMcaUser = parameters.get("mcauser") != null ? parameters.get("mcauser").toString().trim() : "";
            String liveAddress = parameters.get("address") != null ? parameters.get("address").toString().trim() : "";

            report.put("channelGuarded", channelName);
            report.put("liveUserSource", liveUserSrc);
            report.put("liveMcaUser", liveMcaUser);
            report.put("liveAddressMap", liveAddress);

            // 3. Drill-down Configuration Drift Assertions Layer
            List<String> driftViolations = new ArrayList<>();

            if (expectedUserSrc == null) expectedUserSrc = "";
            if (expectedMcaUser == null) expectedMcaUser = "";
            if (expectedAddressMap == null) expectedAddressMap = "";

            if (!liveUserSrc.equalsIgnoreCase(expectedUserSrc)) {
                driftViolations.add(String.format("USERSRC Drift, Actual [%s] differs from Expected [%s]", liveUserSrc, expectedUserSrc));
            }
            if (!liveMcaUser.equalsIgnoreCase(expectedMcaUser)) {
                driftViolations.add(String.format("MCAUSER Drift, Actual [%s] differs from Expected [%s]", liveMcaUser, expectedMcaUser));
            }
            if (!liveAddress.equalsIgnoreCase(expectedAddressMap)) {
                driftViolations.add(String.format("ADDRESS Drift, Actual [%s] differs from Expected [%s]", liveAddress, expectedAddressMap));
            }

            // 4. Final Evaluation Logic Block
            if (!driftViolations.isEmpty()) {
                report.put("status", "DRIFT_DETECTED");
                report.put("violations", driftViolations);
            } else {
                report.put("status", "PASSED");
                report.put("reason", "Configuration matches pre-defined compliance snapshot baseline.");
            }
            
        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Security audit query rejected by engine context: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // TEST 2: ACCESS RIGHTS TEST (Intentional Violation Execution)
    // =========================================================================
    public Map<String, Object> executeAccessRightsTest(String sourceQmgr, String targetQueue) {
        Map<String, Object> report = new HashMap<>();
        String messagingUrl = "/" + sourceQmgr + "/queue/" + targetQueue + "/message";
        
        try {
            // Attempt to write a payload using a client initialized with bad or restricted rights
            this.messagingClient.post()
                    .uri(messagingUrl)
                    .contentType(MediaType.TEXT_PLAIN)
                    .body("INTENTIONAL_SECURITY_PROBE")
                    .retrieve()
                    .toBodilessEntity();
            
            // If the call completes without an exception, the gate failed to block unauthorized writes
            report.put("status", "FAILED");
            report.put("error", "SECURITY BREACH: Restricted client successfully injected a message into a guarded queue.");
            
        } catch (HttpClientErrorException.Forbidden | HttpClientErrorException.Unauthorized ex) {
            // The test PASSES when the MQ gateway catches the infraction and returns a 401 or 403 status code
            report.put("status", "PASSED");
            report.put("httpStatusCodeReturned", ex.getStatusCode().value());
            report.put("reason", "Gate functioning perfectly. Unauthorized data inject attempt safely rejected.");
        } catch (Exception e) {
            report.put("status", "FAILED");
            report.put("error", "Unexpected framework execution failure: " + e.getMessage());
        }
        return report;
    }

    // =========================================================================
    // TEST 3: PROACTIVE TLS CIPHER AUDIT (Extract & Verify)
    // =========================================================================
    public Map<String, Object> executeProactiveTlsAudit(String mqHost, int port) {
        Map<String, Object> report = new HashMap<>();
        
        // Define an unmodifiable internal blacklist of weak/deprecated ciphers
        // (e.g., 3DES, RC4, NULL ciphers, old anonymous suites, or legacy RSA specs)
        Set<String> weakCipherBlacklist = Set.of(
            "SSL_RSA_WITH_3DES_EDE_CBC_SHA",
            "TLS_RSA_WITH_3DES_EDE_CBC_SHA",
            "SSL_RSA_WITH_RC4_128_SHA",
            "TLS_RSA_WITH_RC4_128_SHA",
            "TLS_ECDHE_RSA_WITH_3DES_EDE_CBC_SHA",
            "TLS_RSA_WITH_AES_128_CBC_SHA",
            "TLS_RSA_WITH_AES_256_CBC_SHA"
        );

        try {
            // 1. Initialize a clean, default SSL context that negotiates using maximum system capability
            SSLContext sslContext = SSLContext.getInstance("TLSv1.2");
            
            // Use an unvalidated trust manager since we only want to audit the cipher suite capability,
            // not validate the trust chain in this specific test.
            TrustManager[] trustAllCerts = new TrustManager[]{
                new X509TrustManager() {
                    public X509Certificate[] getAcceptedIssuers() { return new X509Certificate[0]; }
                    public void checkClientTrusted(X509Certificate[] certs, String authType) {}
                    public void checkServerTrusted(X509Certificate[] certs, String authType) {}
                }
            };
            sslContext.init(null, trustAllCerts, new SecureRandom());
            SSLSocketFactory factory = sslContext.getSocketFactory();

            try (SSLSocket socket = (SSLSocket) factory.createSocket()) {
                socket.setSoTimeout(3000);
                
                // 2. Connect to the native MQ listener port (e.g., 1414)
                socket.connect(new InetSocketAddress(mqHost, port), 3000);
                
                // 3. Trigger the live TLS negotiation handshake
                socket.startHandshake();
                
                // 4. Extract the cipher suite the server dynamically selected
                SSLSession session = socket.getSession();
                String negotiatedCipher = session.getCipherSuite();
                String protocolVersion = session.getProtocol();

                report.put("connectedHost", mqHost + ":" + port);
                report.put("activeTlsProtocol", protocolVersion);
                report.put("liveNegotiatedCipher", negotiatedCipher);

                // 5. Compare the live cipher against our blacklist
                if (weakCipherBlacklist.contains(negotiatedCipher)) {
                    report.put("status", "FAILED");
                    report.put("error", "SECURITY CONTRAVENTION: The server is actively utilizing a blacklisted weak cipher.");
                } else if (negotiatedCipher.contains("_CBC_")) {
                    report.put("status", "DEGRADED");
                    report.put("warning", "The server negotiated a CBC-mode cipher. Consider upgrading to secure GCM/SHA384 variants.");
                } else {
                    report.put("status", "PASSED");
                    report.put("reason", "Secure cryptographic layer validated. Cipher suite is compliant.");
                }
            }
        } catch (javax.net.ssl.SSLHandshakeException she) {
            report.put("status", "FAILED");
            report.put("error", "TLS Handshake rejected completely by server or mismatch occurred: " + she.getMessage());
        } catch (Exception e) {
            report.put("status", "ERROR");
            report.put("error", "Failed to negotiate transport socket: " + e.getMessage());
        }
        return report;
    }
}
