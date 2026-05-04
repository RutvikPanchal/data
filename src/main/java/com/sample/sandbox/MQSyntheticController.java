package com.sample.sandbox;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ibm.mq.jakarta.jms.MQConnectionFactory;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;

import jakarta.jms.*;

import com.ibm.mq.MQQueueManager;
import com.ibm.mq.constants.CMQC;
import com.ibm.mq.pcf.*;

import javax.net.ssl.HttpsURLConnection;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.URI;
import java.net.http.*;
import java.util.*;

@RestController
public class MQSyntheticController {

    // =========================
    // TOPOLOGY
    // =========================
    private final String MQ1_HOST = "localhost";
    private final int MQ1_PORT = 1414;

    private final String MQ2_HOST = "localhost";
    private final int MQ2_PORT = 1415;

    private final String QM1 = "QM1";
    private final String QM2 = "QM2";

    private final String CHANNEL = "QM1.TO.QM2";

    // =========================
    // JMS
    // =========================
    private MQConnectionFactory cf1;
    private MQConnectionFactory cf2;

    private Session session1;
    private Session session2;

    private MessageProducer producer;
    private MessageConsumer consumer;

    // =========================================================
    // 🖥 UI
    // =========================================================
    @GetMapping("/")
    public String ui() {
        return """
        <html>
        <head>
        <title>MQ Synthetic Dashboard</title>
        <style>
        body { font-family: Arial; background:#111; color:#eee; padding:20px; }
        button { margin:5px; padding:10px; }
        pre { background:#222; padding:15px; border-radius:6px; }
        </style>
        </head>
        <body>

        <h2>MQ Synthetic Testing (MQ1 → MQ2)</h2>

        <button onclick="call('/mq/config')">Init</button>
        <button onclick="call('/mq/test/topology')">Topology</button>
        <button onclick="call('/mq/test/e2e')">E2E</button>

        <hr>

        <button onclick="call('/mq/test/socket/mq1')">MQ1 Socket</button>
        <button onclick="call('/mq/test/socket/mq2')">MQ2 Socket</button>

        <hr>

        <button onclick="call('/mq/pcf/mq1/channel')">PCF MQ1 Channel</button>
        <button onclick="call('/mq/rest/mq2/queue')">REST MQ2 Queue</button>

        <h3>Output</h3>
        <pre id="out">Ready</pre>

        <script>
        async function call(url) {
            document.getElementById("out").innerText = "Running...";
            try {
                const res = await fetch(url);
                const text = await res.text();
                try {
                    document.getElementById("out").innerText =
                        JSON.stringify(JSON.parse(text), null, 2);
                } catch {
                    document.getElementById("out").innerText = text;
                }
            } catch (e) {
                document.getElementById("out").innerText = e;
            }
        }
        </script>

        </body>
        </html>
        """;
    }

    // =========================================================
    // INIT (MQ1 + MQ2 separated correctly)
    // =========================================================
    @GetMapping("/mq/config")
    public String config() {
        try {
            // MQ1 PRODUCER
            cf1 = new MQConnectionFactory();
            cf1.setHostName(MQ1_HOST);
            cf1.setPort(MQ1_PORT);
            cf1.setQueueManager(QM1);
            cf1.setChannel("DEV.APP.SVRCONN");
            cf1.setTransportType(WMQConstants.WMQ_CM_CLIENT);

            Connection c1 = cf1.createConnection("app", "password");
            c1.start();
            session1 = c1.createSession(false, Session.AUTO_ACKNOWLEDGE);
            producer = session1.createProducer(session1.createQueue("REMOTE.Q"));

            // MQ2 CONSUMER
            cf2 = new MQConnectionFactory();
            cf2.setHostName(MQ2_HOST);
            cf2.setPort(MQ2_PORT);
            cf2.setQueueManager(QM2);
            cf2.setChannel("DEV.APP.SVRCONN");
            cf2.setTransportType(WMQConstants.WMQ_CM_CLIENT);

            Connection c2 = cf2.createConnection("app", "password");
            c2.start();
            session2 = c2.createSession(false, Session.AUTO_ACKNOWLEDGE);
            consumer = session2.createConsumer(session2.createQueue("TARGET.Q"));

            return "MQ1 + MQ2 READY";

        } catch (Exception e) {
            return classifyError(e);
        }
    }

    // =========================================================
    // E2E FLOW
    // =========================================================
    @GetMapping("/mq/test/e2e")
    public Map<String, Object> e2e() {
        Map<String, Object> r = new HashMap<>();

        try {
            long start = System.currentTimeMillis();

            String msg = "probe-" + start;

            producer.send(session1.createTextMessage(msg));
            Message m = consumer.receive(5000);

            long end = System.currentTimeMillis();

            if (m == null) {
                r.put("status", "FAIL");
                r.put("reason", "NO_MESSAGE_ON_MQ2");
                return r;
            }

            String body = m.getBody(String.class);

            r.put("status", "SUCCESS");
            r.put("flow", "MQ1 → MQ2");
            r.put("latencyMs", end - start);
            r.put("match", msg.equals(body));

        } catch (Exception e) {
            r.put("status", "ERROR");
            r.put("reason", classifyError(e));
        }

        return r;
    }

    // =========================================================
    // SOCKET TEST
    // =========================================================
    @GetMapping("/mq/test/socket/mq1")
    public Map<String, Object> mq1() {
        return socket(MQ1_HOST, MQ1_PORT);
    }

    @GetMapping("/mq/test/socket/mq2")
    public Map<String, Object> mq2() {
        return socket(MQ2_HOST, MQ2_PORT);
    }

    private Map<String, Object> socket(String h, int p) {
        Map<String, Object> r = new HashMap<>();
        try (Socket s = new Socket()) {
            s.connect(new InetSocketAddress(h, p), 2000);
            r.put("reachable", true);
        } catch (Exception e) {
            r.put("reachable", false);
            r.put("error", classifyError(e));
        }
        return r;
    }

    // =========================================================
    // PCF (FIXED - NO 2495)
    // =========================================================
    @GetMapping("/mq/pcf/mq1/channel")
    public Map<String, Object> pcf() {
        Map<String, Object> r = new HashMap<>();

        try {
            Hashtable<String, Object> props = new Hashtable<>();
            props.put(CMQC.CHANNEL_PROPERTY, "DEV.ADMIN.SVRCONN");
            props.put(CMQC.HOST_NAME_PROPERTY, MQ1_HOST);
            props.put(CMQC.PORT_PROPERTY, MQ1_PORT);
            props.put(CMQC.USER_ID_PROPERTY, "admin");
            props.put(CMQC.PASSWORD_PROPERTY, "password");
            props.put(CMQC.TRANSPORT_PROPERTY, CMQC.TRANSPORT_MQSERIES_CLIENT);

            MQQueueManager qmgr = new MQQueueManager(QM1, props);
            PCFMessageAgent agent = new PCFMessageAgent(qmgr);

            PCFMessage req = new PCFMessage(CMQCFC.MQCMD_INQUIRE_CHANNEL_STATUS);
            req.addParameter(CMQCFC.MQCACH_CHANNEL_NAME, CHANNEL);
            req.addParameter(CMQCFC.MQIACH_CHANNEL_INSTANCE_TYPE, CMQC.MQOT_CURRENT_CHANNEL);

            PCFMessage[] res = agent.send(req);

            if (res.length > 0) {
                int code = res[0].getIntParameterValue(CMQCFC.MQIACH_CHANNEL_STATUS);
                r.put("status", map(code));
            } else {
                r.put("status", "NOT_FOUND");
            }

            agent.disconnect();
            qmgr.disconnect();

        } catch (Exception e) {
            r.put("error", classifyError(e));
        }

        return r;
    }

    // =========================================================
    // REST MQ2
    // =========================================================
    @GetMapping("/mq/rest/mq2/queue")
    public String rest() {
        try {
            trustAll(); // DEV ONLY

            HttpClient client = HttpClient.newHttpClient();

            String url = "https://localhost:9443/ibmmq/rest/v2/admin/qmgr/" +
                    QM2 + "/queue/TARGET.Q";

            HttpRequest req = HttpRequest.newBuilder()
                    .uri(URI.create(url))
                    .header("Accept", "application/json")
                    .header("Authorization", "Basic " + auth("app", "password"))
                    .GET()
                    .build();

            return client.send(req, HttpResponse.BodyHandlers.ofString()).body();

        } catch (Exception e) {
            return classifyError(e);
        }
    }

    // =========================================================
    // TOPOLOGY
    // =========================================================
    @GetMapping("/mq/test/topology")
    public Map<String, Object> topo() {
        Map<String, Object> r = new HashMap<>();
        r.put("mq1", mq1());
        r.put("mq2", mq2());
        r.put("e2e", e2e());
        return r;
    }

    // =========================================================
    // ERROR CLASSIFICATION (IMPORTANT FOR SYNTHETIC TESTING)
    // =========================================================
    private String classifyError(Exception e) {
        String m = e.getMessage();
        if (m.contains("MQRC")) return "MQ_ERROR: " + m;
        if (m.contains("PKIX")) return "TLS_ERROR: " + m;
        if (m.contains("refused")) return "NETWORK_ERROR: " + m;
        if (m.contains("2495")) return "PCF_CONNECTION_ERROR: " + m;
        return "UNKNOWN_ERROR: " + m;
    }

    private String map(int c) {
        switch (c) {
            case 6: return "RUNNING";
            case 8: return "STOPPED";
            case 3: return "RETRYING";
            default: return "UNKNOWN(" + c + ")";
        }
    }

    private String auth(String u, String p) {
        return Base64.getEncoder().encodeToString((u + ":" + p).getBytes());
    }

    // DEV ONLY
    private void trustAll() {
        try {
            HttpsURLConnection.setDefaultHostnameVerifier((h, s) -> true);
        } catch (Exception ignored) {}
    }
}
