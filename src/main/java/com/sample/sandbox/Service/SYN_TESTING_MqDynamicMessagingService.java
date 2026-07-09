package com.sample.sandbox.Service;

import com.ibm.mq.jakarta.jms.MQConnectionFactory;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;
import jakarta.jms.ConnectionFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

@Service
public class SYN_TESTING_MqDynamicMessagingService {

    /**
     * Sends a message by dynamically building the connection infrastructure at runtime.
     */
    public void sendDynamicMessage(String host, int port, String channel, String qmgr, String queueName, String payload) {
        try {
            JmsTemplate jmsTemplate = buildDirectTemplate(host, port, channel, qmgr);
            jmsTemplate.convertAndSend(queueName, payload);
            System.out.println(String.format("Successfully routed payload to [%s] on QMGR [%s] via %s", queueName, qmgr, host));
        } catch (Exception e) {
            System.err.println(String.format("Dynamic send failed for host [%s], qmgr [%s]", host, qmgr));
            throw new IllegalStateException("Failed to send message", e);
        }
    }

    /**
     * Destructively reads and deletes the oldest available message from a queue at runtime.
     */
    public String receiveAndDeleteMessage(String host, int port, String channel, String qmgr, String queueName, long timeoutMs) {
        try {
            JmsTemplate jmsTemplate = buildDirectTemplate(host, port, channel, qmgr);
            jmsTemplate.setReceiveTimeout(timeoutMs);

            System.out.println(String.format("Attempting to destructively read from queue [%s] on %s...", queueName, host));
            Object messagePayload = jmsTemplate.receiveAndConvert(queueName);

            if (messagePayload instanceof String) {
                return (String) messagePayload;
            } else if (messagePayload != null) {
                return messagePayload.toString();
            } else {
                return null;
            }
        } catch (Exception e) {
            System.err.println(String.format("Dynamic read/delete failed for host [%s], qmgr [%s]", host, qmgr));
            throw new IllegalStateException("Failed to receive and delete message", e);
        }
    }

    /**
     * Private helper utilizing a DIRECT concrete instance instantiation.
     * Bypasses the JmsFactoryFactory SPI lookup entirely to eliminate JMSCC0091.
     */
    private JmsTemplate buildDirectTemplate(String host, int port, String channel, String qmgr) throws Exception {
        
        // CRITICAL FIX: Direct constructor initialization bypasses the broken factory lookup engine!
        MQConnectionFactory cf = new MQConnectionFactory();

        // Inject the runtime transport variables directly into the object instance
        cf.setHostName(host);
        cf.setPort(port);
        cf.setChannel(channel);
        cf.setQueueManager(qmgr);
        
        // Enforce TCP Client connectivity mode manually
        cf.setTransportType(WMQConstants.WMQ_CM_CLIENT);

        // Optional Credentials block if your admin channel enforces identification constraints:
        cf.setStringProperty(WMQConstants.USERID, "admin_user");
        cf.setStringProperty(WMQConstants.PASSWORD, "password");

        return new JmsTemplate((ConnectionFactory) cf);
    }
}
