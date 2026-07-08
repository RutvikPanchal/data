// package com.sample.sandbox.Service;

// import com.ibm.mq.jakarta.jms.MQConnectionFactory;
// import com.ibm.msg.client.jakarta.wmq.WMQConstants;
// import com.sample.sandbox.Config.MQConfig;

// import jakarta.annotation.PreDestroy;
// import jakarta.jms.Connection;
// import jakarta.jms.MessageConsumer;
// import jakarta.jms.MessageProducer;
// import jakarta.jms.Session;

// import org.springframework.stereotype.Service;

// @Service
// public class MQConfigService {

//     private final MQConfig props;

//     // MQ1
//     private MQConnectionFactory cf1;
//     private Connection connection1;
//     private Session session1;
//     private MessageProducer producer;

//     // MQ2
//     private MQConnectionFactory cf2;
//     private Connection connection2;
//     private Session session2;
//     private MessageConsumer consumer;

//     public MQConfigService(MQConfig props) {
//         this.props = props;
//     }

//     public void initialize() throws Exception {

//         initializeMq1();
//         initializeMq2();
//     }

//     // =========================================================
//     // MQ1
//     // =========================================================

//     private void initializeMq1() throws Exception {

//         cf1 = new MQConnectionFactory();

//         cf1.setHostName(props.getQm1().getHost());
//         cf1.setPort(props.getQm1().getPort());
//         cf1.setQueueManager(props.getQm1().getQueueManager());
//         cf1.setChannel(props.getQm1().getChannel());
//         cf1.setTransportType(WMQConstants.WMQ_CM_CLIENT);

//         connection1 = cf1.createConnection(
//                 props.getQm1().getUsername(),
//                 props.getQm1().getPassword());

//         connection1.start();

//         session1 = connection1.createSession(
//                 false,
//                 Session.AUTO_ACKNOWLEDGE);

//         producer = session1.createProducer(
//                 session1.createQueue(
//                         props.getQm1().getQueue()));
//     }

//     // =========================================================
//     // MQ2
//     // =========================================================

//     private void initializeMq2() throws Exception {

//         cf2 = new MQConnectionFactory();

//         cf2.setHostName(props.getQm2().getHost());
//         cf2.setPort(props.getQm2().getPort());
//         cf2.setQueueManager(props.getQm2().getQueueManager());
//         cf2.setChannel(props.getQm2().getChannel());
//         cf2.setTransportType(WMQConstants.WMQ_CM_CLIENT);

//         connection2 = cf2.createConnection(
//                 props.getQm2().getUsername(),
//                 props.getQm2().getPassword());

//         connection2.start();

//         session2 = connection2.createSession(
//                 false,
//                 Session.AUTO_ACKNOWLEDGE);

//         consumer = session2.createConsumer(
//                 session2.createQueue(
//                         props.getQm2().getQueue()));
//     }

//     // =========================================================
//     // GETTERS
//     // =========================================================

//     public Session getSession1() {
//         return session1;
//     }

//     public Session getSession2() {
//         return session2;
//     }

//     public MessageProducer getProducer() {
//         return producer;
//     }

//     public MessageConsumer getConsumer() {
//         return consumer;
//     }

//     // =========================================================
//     // CLEANUP
//     // =========================================================

//     @PreDestroy
//     public void shutdown() {

//         closeQuietly(consumer);
//         closeQuietly(producer);

//         closeQuietly(session1);
//         closeQuietly(session2);

//         closeQuietly(connection1);
//         closeQuietly(connection2);
//     }

//     private void closeQuietly(AutoCloseable c) {

//         if (c == null) {
//             return;
//         }

//         try {
//             c.close();
//         } catch (Exception ignored) {
//         }
//     }
// }

package com.example.mqdemo;

import com.ibm.msg.client.jakarta.jms.JmsConnectionFactory;
import com.ibm.msg.client.jakarta.jms.JmsFactoryFactory;
import com.ibm.msg.client.jakarta.wmq.WMQConstants;
import jakarta.jms.ConnectionFactory;
import jakarta.jms.JMSException;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Service;

@Service
public class MqDynamicMessagingService {

    /**
     * Sends a message by dynamically building the connection infrastructure at runtime.
     */
    public void sendDynamicMessage(String host, int port, String channel, String qmgr, String queueName, String payload) {
        try {
            JmsTemplate jmsTemplate = buildDynamicTemplate(host, port, channel, qmgr);
            jmsTemplate.convertAndSend(queueName, payload);
            System.out.println(String.format("Successfully routed payload to [%s] on QMGR [%s] via %s", queueName, qmgr, host));
        } catch (Exception e) {
            System.err.println(String.format("Dynamic send failed for host [%s], qmgr [%s]", host, qmgr));
            throw new IllegalStateException("Failed to send message", e);
        }
    }

    /**
     * Destructively reads and deletes the oldest available message from a queue at runtime.
     * 
     * @param timeoutMs The maximum time in milliseconds to wait for a message if the queue is empty.
     * @return The text payload of the deleted message, or null if the queue was empty.
     */
    public String receiveAndDeleteMessage(String host, int port, String channel, String qmgr, String queueName, long timeoutMs) {
        try {
            JmsTemplate jmsTemplate = buildDynamicTemplate(host, port, channel, qmgr);
            
            // Set how long to wait for a message to arrive before timing out
            jmsTemplate.setReceiveTimeout(timeoutMs);

            System.out.println(String.format("Attempting to destructively read from queue [%s] on %s...", queueName, host));
            
            // This operation pulls the message off the queue and commits the removal
            Object messagePayload = jmsTemplate.receiveAndConvert(queueName);

            if (messagePayload instanceof String) {
                System.out.println("Success: Message consumed and permanently removed from queue.");
                return (String) messagePayload;
            } else if (messagePayload != null) {
                System.out.println("Success: Non-string message consumed and removed.");
                return messagePayload.toString();
            } else {
                System.out.println("Timeout: No messages found on the queue to delete.");
                return null;
            }

        } catch (Exception e) {
            System.err.println(String.format("Dynamic read/delete failed for host [%s], qmgr [%s]", host, qmgr));
            throw new IllegalStateException("Failed to receive and delete message", e);
        }
    }

    /**
     * Private helper to encapsulate boilerplate connection factory generation logic on the fly.
     */
    private JmsTemplate buildDynamicTemplate(String host, int port, String channel, String qmgr) throws JMSException {
        JmsFactoryFactory ff = JmsFactoryFactory.getInstance(WMQConstants.WMQ_PROVIDER);
        JmsConnectionFactory cf = ff.createConnectionFactory();

        cf.setStringProperty(WMQConstants.WMQ_HOST_NAME, host);
        cf.setIntProperty(WMQConstants.WMQ_PORT, port);
        cf.setStringProperty(WMQConstants.WMQ_CHANNEL, channel);
        cf.setStringProperty(WMQConstants.WMQ_QUEUE_MANAGER, qmgr);
        cf.setIntProperty(WMQConstants.WMQ_CONNECTION_MODE, WMQConstants.WMQ_CM_CLIENT);

        // Optional Credentials:
        // cf.setStringProperty(WMQConstants.USERID, "admin_user");
        // cf.setStringProperty(WMQConstants.PASSWORD, "password");

        return new JmsTemplate((ConnectionFactory) cf);
    }
}
