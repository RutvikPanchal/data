package com.sample.sandbox;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import com.ibm.mq.jakarta.jms.MQConnectionFactory;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;

import jakarta.jms.Connection;
import jakarta.jms.Session;
import jakarta.jms.Queue;
import jakarta.jms.MessageProducer;
import jakarta.jms.MessageConsumer;

@RestController
public class RESTController {
    
    private MQConnectionFactory connectionFactory;
    private Session session;
    private MessageProducer producer;
    private MessageConsumer consumer;

    @GetMapping("/config")
    public String configureConnectionFactory() {
        try {
            connectionFactory = new MQConnectionFactory();
            connectionFactory.setHostName("localhost");
            connectionFactory.setPort(1414);
            connectionFactory.setQueueManager("QM1");
            connectionFactory.setChannel("DEV.APP.SVRCONN");
            connectionFactory.setTransportType(WMQConstants.WMQ_CM_CLIENT);

            Connection connection = connectionFactory.createConnection("app", "password");
            connection.start();
            session = connection.createSession(false, jakarta.jms.Session.AUTO_ACKNOWLEDGE);
            Queue queue = session.createQueue("DEV.QUEUE.1");
            producer = session.createProducer(queue);
            consumer = session.createConsumer(queue);

        }
        catch (Exception e) {
            return e.getMessage();
        }
        return "MQConnectionFactory configured successfully";
    }

    @GetMapping("/send")
    public String sendMessage(String message) {
        try {
            producer.send(session.createTextMessage(message));
        }
        catch (Exception e) {
            return e.getMessage();
        }
        return "Message sent successfully";
    }

    @GetMapping("/receive")
    public String receiveMessage() {
        try {
            return consumer.receive(2000).getBody(String.class);
        }
        catch (Exception e) {
            e.printStackTrace();
            return e.getMessage();
        }
    }

    @GetMapping("/1a")
    public String e2eTest() {
        try {
            String payload = "test-" + System.currentTimeMillis();
            long start = System.currentTimeMillis();

            producer.send(session.createTextMessage(payload));
            var msg = consumer.receive(5000);
            long end = System.currentTimeMillis();

            if (msg == null) {
                return "FAIL: No message received";
            }

            String received = msg.getBody(String.class);
            if (!payload.equals(received)) {
                return "FAIL: Payload mismatch";
            }

            return "SUCCESS: latency=" + (end - start) + "ms";
        }
        catch (Exception e) {
            return "FAIL: " + e.getMessage();
        }
    }

    @GetMapping("1b")
    public String socketTest() {
        try (java.net.Socket socket = new java.net.Socket()) {
            socket.connect(new java.net.InetSocketAddress("localhost", 1414), 3000);
            return "SUCCESS: MQ port reachable";
        } catch (Exception e) {
            return "FAIL: " + e.getMessage();
        }
    }
}
