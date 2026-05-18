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