package com.sample.sandbox.Service;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import javax.net.ssl.SSLContext;
import javax.net.ssl.TrustManager;
import javax.net.ssl.X509TrustManager;
import java.net.http.HttpClient;
import java.security.SecureRandom;
import java.security.cert.X509Certificate;
import java.time.Duration;

@Component
public class SYN_TESTING_MqRestClientFactory {

    public static final String ADMIN_API_PATH = "/ibmmq/rest/v3/admin/action/qmgr";
    public static final String MESSAGING_API_PATH = "/ibmmq/rest/v3/messaging/qmgr";

    private final String adminUsername;
    private final String adminPassword;
    private final JdkClientHttpRequestFactory requestFactory;

    public SYN_TESTING_MqRestClientFactory(
            @Value("${mq.rest.admin-username:admin}") String adminUsername,
            @Value("${mq.rest.admin-password:password}") String adminPassword) {
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.requestFactory = buildRequestFactory();
    }

    private JdkClientHttpRequestFactory buildRequestFactory() {
        try {
            TrustManager[] trustAllCerts = new TrustManager[]{
                    new X509TrustManager() {
                        public X509Certificate[] getAcceptedIssuers() {
                            return new X509Certificate[0];
                        }
                        public void checkClientTrusted(X509Certificate[] certs, String authType) {
                        }
                        public void checkServerTrusted(X509Certificate[] certs, String authType) {
                        }
                    }
            };

            SSLContext sslContext = SSLContext.getInstance("TLS");
            sslContext.init(null, trustAllCerts, new SecureRandom());

            HttpClient httpClient = HttpClient.newBuilder()
                    .sslContext(sslContext)
                    .connectTimeout(Duration.ofSeconds(5))
                    .sslParameters(new javax.net.ssl.SSLParameters() {{
                        setEndpointIdentificationAlgorithm("");
                    }})
                    .build();

            return new JdkClientHttpRequestFactory(httpClient);
        } catch (Exception e) {
            throw new IllegalStateException("Failed to initialize insecure RestClient configuration context", e);
        }
    }

    public RestClient createClient() {
        return RestClient.builder()
                .requestFactory(this.requestFactory)
                .defaultHeader("ibm-mq-rest-csrf-token", "token")
                .defaultHeaders(headers -> headers.setBasicAuth(adminUsername, adminPassword))
                .build();
    }

    public String getAdminApiPath() { return ADMIN_API_PATH; }
    public String getMessagingApiPath() { return MESSAGING_API_PATH; }

    public String buildHostUrl(String qmgr) {
        if (qmgr == null || qmgr.isEmpty()) {
            throw new IllegalArgumentException("Queue manager name must not be null or empty");
        }
        if (qmgr.equals("QM1")) {
            return "https://localhost:9443";
        } else if (qmgr.equals("QM2")) {
            return "https://localhost:9444";
        } else {
            throw new IllegalArgumentException("Unknown queue manager name: " + qmgr);
        }
    }
}
