package com.sample.sandbox.Config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "mq")
public class MQConfig {

    private QueueManager qm1 = new QueueManager();
    private QueueManager qm2 = new QueueManager();
    
    private Pcf pcf = new Pcf();
    private Rest rest = new Rest();

    public QueueManager getQm1() { return qm1; }
    public void setQm1(QueueManager qm1) { this.qm1 = qm1; }

    public QueueManager getQm2() { return qm2; }
    public void setQm2(QueueManager qm2) { this.qm2 = qm2; }

    public Pcf getPcf() { return pcf; }
    public void setPcf(Pcf pcf) { this.pcf = pcf; }

    public Rest getRest() { return rest; }
    public void setRest(Rest rest) { this.rest = rest; }

    public static class QueueManager {
        private int port;
        private String host;
        private String queueManager;
        private String channel;
        private String username;
        private String password;
        private String queue;

        public String getHost() { return host; }
        public void setHost(String host) { this.host = host; }

        public int getPort() { return port; }
        public void setPort(int port) { this.port = port; }

        public String getQueueManager() { return queueManager; }
        public void setQueueManager(String queueManager) { this.queueManager = queueManager; }

        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }

        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }

        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }

        public String getQueue() { return queue; }
        public void setQueue(String queue) { this.queue = queue; }
    }

    public static class Pcf {
        private String channel;
        private String username;
        private String password;
        private String monitoredChannel;

        public String getChannel() { return channel; }
        public void setChannel(String channel) { this.channel = channel; }
        
        public String getUsername() { return username; }
        public void setUsername(String username) { this.username = username; }
        
        public String getPassword() { return password; }
        public void setPassword(String password) { this.password = password; }
        
        public String getMonitoredChannel() { return monitoredChannel; }
        public void setMonitoredChannel(String monitoredChannel) { this.monitoredChannel = monitoredChannel; }
    }

    public static class Rest {
        private String baseUrl;

        public String getBaseUrl() { return baseUrl; }
        public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    }
}
