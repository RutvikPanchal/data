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
public class MqRestClientFactory {

    private final String defaultBaseUrl;
    private final String adminUsername;
    private final String adminPassword;
    private final String messagingUsername;
    private final String messagingPassword;
    private final JdkClientHttpRequestFactory requestFactory;

    public MqRestClientFactory(
            @Value("${mq.rest.base-url:https://localhost:9443}") String defaultBaseUrl,
            @Value("${mq.rest.admin-username:admin}") String adminUsername,
            @Value("${mq.rest.admin-password:password}") String adminPassword,
            @Value("${mq.rest.messaging-username:app}") String messagingUsername,
            @Value("${mq.rest.messaging-password:password}") String messagingPassword) {
        this.defaultBaseUrl = defaultBaseUrl;
        this.adminUsername = adminUsername;
        this.adminPassword = adminPassword;
        this.messagingUsername = messagingUsername;
        this.messagingPassword = messagingPassword;
        this.requestFactory = buildRequestFactory();
    }

    public RestClient createClient(String baseUrl, String username, String password) {
        String resolvedBaseUrl = (baseUrl == null || baseUrl.isBlank()) ? this.defaultBaseUrl : baseUrl;
        return RestClient.builder()
                .requestFactory(this.requestFactory)
                .baseUrl(resolvedBaseUrl)
                .defaultHeader("ibm-mq-rest-csrf-token", "postman")
                .defaultHeaders(headers -> headers.setBasicAuth(username, password))
                .build();
    }

    public RestClient createAdminClient(String baseUrl) {
        return createClient(baseUrl, this.adminUsername, this.adminPassword);
    }

    public RestClient createMessagingClient(String baseUrl) {
        return createClient(baseUrl, this.messagingUsername, this.messagingPassword);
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
}
