// package com.sample.sandbox.Controllers;

// import com.ibm.mq.MQQueueManager;
// import com.ibm.mq.constants.CMQC;
// import com.ibm.mq.pcf.CMQCFC;
// import com.ibm.mq.pcf.PCFMessage;
// import com.ibm.mq.pcf.PCFMessageAgent;
// import com.sample.sandbox.Config.MQConfig;
// import com.sample.sandbox.Service.MQConfigService;

// import jakarta.jms.Message;

// import org.springframework.web.bind.annotation.GetMapping;
// import org.springframework.web.bind.annotation.RestController;

// import javax.net.ssl.HttpsURLConnection;
// import java.net.InetSocketAddress;
// import java.net.Socket;
// import java.net.URI;
// import java.net.http.HttpClient;
// import java.net.http.HttpRequest;
// import java.net.http.HttpResponse;
// import java.util.Base64;
// import java.util.HashMap;
// import java.util.Hashtable;
// import java.util.Map;

// @RestController
// public class MQSyntheticController {

//     private final MQConfigService mqConfigService;
//     private final MQConfig props;

//     public MQSyntheticController(
//             MQConfigService mqConfigService,
//             MQConfig props) {

//         this.mqConfigService = mqConfigService;
//         this.props = props;
//     }

//     // =========================================================
//     // MQ INIT
//     // =========================================================

//     @GetMapping("/mq/config")
//     public String config() {

//         try {

//             mqConfigService.initialize();

//             return "MQ1 + MQ2 READY";

//         } catch (Exception e) {

//             return classifyError(e);
//         }
//     }

//     // =========================================================
//     // E2E TEST
//     // =========================================================

//     @GetMapping("/mq/test/e2e")
//     public Map<String, Object> e2e() {

//         Map<String, Object> response = new HashMap<>();

//         try {

//             long start = System.currentTimeMillis();

//             String message = "probe-" + start;

//             mqConfigService
//                     .getProducer()
//                     .send(
//                             mqConfigService
//                                     .getSession1()
//                                     .createTextMessage(message));

//             Message receivedMessage =
//                     mqConfigService
//                             .getConsumer()
//                             .receive(5000);

//             long end = System.currentTimeMillis();

//             if (receivedMessage == null) {

//                 response.put("status", "FAIL");
//                 response.put("reason", "NO_MESSAGE_ON_MQ2");

//                 return response;
//             }

//             String body = receivedMessage.getBody(String.class);

//             response.put("status", "SUCCESS");
//             response.put("flow", "MQ1 → MQ2");
//             response.put("latencyMs", end - start);
//             response.put("match", message.equals(body));

//         } catch (Exception e) {

//             response.put("status", "ERROR");
//             response.put("reason", classifyError(e));
//         }

//         return response;
//     }

//     // =========================================================
//     // SOCKET TESTS
//     // =========================================================

//     @GetMapping("/mq/test/socket/mq1")
//     public Map<String, Object> mq1Socket() {

//         return socket(
//                 props.getQm1().getHost(),
//                 props.getQm1().getPort());
//     }

//     @GetMapping("/mq/test/socket/mq2")
//     public Map<String, Object> mq2Socket() {

//         return socket(
//                 props.getQm2().getHost(),
//                 props.getQm2().getPort());
//     }

//     private Map<String, Object> socket(
//             String host,
//             int port) {

//         Map<String, Object> response = new HashMap<>();

//         try (Socket socket = new Socket()) {

//             socket.connect(
//                     new InetSocketAddress(host, port),
//                     2000);

//             response.put("reachable", true);

//         } catch (Exception e) {

//             response.put("reachable", false);
//             response.put("error", classifyError(e));
//         }

//         return response;
//     }

//     // =========================================================
//     // PCF
//     // =========================================================

//     @GetMapping("/mq/pcf/mq1/channel")
//     public Map<String, Object> pcf() {

//         Map<String, Object> response = new HashMap<>();

//         try {

//             Hashtable<String, Object> connectionProperties =
//                     new Hashtable<>();

//             connectionProperties.put(
//                     CMQC.CHANNEL_PROPERTY,
//                     props.getPcf().getChannel());

//             connectionProperties.put(
//                     CMQC.HOST_NAME_PROPERTY,
//                     props.getQm1().getHost());

//             connectionProperties.put(
//                     CMQC.PORT_PROPERTY,
//                     props.getQm1().getPort());

//             connectionProperties.put(
//                     CMQC.USER_ID_PROPERTY,
//                     props.getPcf().getUsername());

//             connectionProperties.put(
//                     CMQC.PASSWORD_PROPERTY,
//                     props.getPcf().getPassword());

//             connectionProperties.put(
//                     CMQC.TRANSPORT_PROPERTY,
//                     CMQC.TRANSPORT_MQSERIES_CLIENT);

//             MQQueueManager queueManager =
//                     new MQQueueManager(
//                             props.getQm1().getQueueManager(),
//                             connectionProperties);

//             PCFMessageAgent agent =
//                     new PCFMessageAgent(queueManager);

//             PCFMessage request =
//                     new PCFMessage(
//                             CMQCFC.MQCMD_INQUIRE_CHANNEL_STATUS);

//             request.addParameter(
//                     CMQCFC.MQCACH_CHANNEL_NAME,
//                     props.getPcf().getMonitoredChannel());

//             request.addParameter(
//                     CMQCFC.MQIACH_CHANNEL_INSTANCE_TYPE,
//                     CMQC.MQOT_CURRENT_CHANNEL);

//             PCFMessage[] results = agent.send(request);

//             if (results.length > 0) {

//                 int code =
//                         results[0].getIntParameterValue(
//                                 CMQCFC.MQIACH_CHANNEL_STATUS);

//                 response.put("status", map(code));

//             } else {

//                 response.put("status", "NOT_FOUND");
//             }

//             agent.disconnect();
//             queueManager.disconnect();

//         } catch (Exception e) {

//             response.put("error", classifyError(e));
//         }

//         return response;
//     }

//     // =========================================================
//     // REST TEST
//     // =========================================================

//     @GetMapping("/mq/rest/mq2/queue")
//     public String rest() {

//         try {

//             trustAll();

//             HttpClient client = HttpClient.newHttpClient();

//             String url =
//                     props.getRest().getBaseUrl()
//                     + "/ibmmq/rest/v2/admin/qmgr/"
//                     + props.getQm2().getQueueManager()
//                     + "/queue/"
//                     + props.getQm2().getQueue();

//             HttpRequest request =
//                     HttpRequest.newBuilder()
//                             .uri(URI.create(url))
//                             .header(
//                                     "Accept",
//                                     "application/json")
//                             .header(
//                                     "Authorization",
//                                     "Basic " + auth(
//                                             props.getQm2().getUsername(),
//                                             props.getQm2().getPassword()))
//                             .GET()
//                             .build();

//             return client.send(
//                     request,
//                     HttpResponse.BodyHandlers.ofString())
//                     .body();

//         } catch (Exception e) {

//             return classifyError(e);
//         }
//     }

//     // =========================================================
//     // TOPOLOGY
//     // =========================================================

//     @GetMapping("/mq/test/topology")
//     public Map<String, Object> topology() {

//         Map<String, Object> response = new HashMap<>();

//         response.put("mq1", mq1Socket());
//         response.put("mq2", mq2Socket());
//         response.put("e2e", e2e());

//         return response;
//     }

//     // =========================================================
//     // UTILS
//     // =========================================================

//     private String classifyError(Exception e) {

//         String message = e.getMessage();

//         if (message == null) {
//             return "UNKNOWN_ERROR";
//         }

//         if (message.contains("MQRC")) {
//             return "MQ_ERROR: " + message;
//         }

//         if (message.contains("PKIX")) {
//             return "TLS_ERROR: " + message;
//         }

//         if (message.contains("refused")) {
//             return "NETWORK_ERROR: " + message;
//         }

//         if (message.contains("2495")) {
//             return "PCF_CONNECTION_ERROR: " + message;
//         }

//         return "UNKNOWN_ERROR: " + message;
//     }

//     private String map(int code) {

//         return switch (code) {

//             case 6 -> "RUNNING";
//             case 8 -> "STOPPED";
//             case 3 -> "RETRYING";

//             default -> "UNKNOWN(" + code + ")";
//         };
//     }

//     private String auth(
//             String username,
//             String password) {

//         return Base64
//                 .getEncoder()
//                 .encodeToString(
//                         (username + ":" + password).getBytes());
//     }

//     // DEV ONLY
//     private void trustAll() {

//         try {

//             HttpsURLConnection
//                     .setDefaultHostnameVerifier(
//                             (host, session) -> true);

//         } catch (Exception ignored) {
//         }
//     }
// }
