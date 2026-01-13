package com.eventagent.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "eventagent")
public class EventAgentProperties {

    private Kafka kafka = new Kafka();
    private Worker worker = new Worker();
    private Backpressure backpressure = new Backpressure();
    private Retry retry = new Retry();
    private Cleanup cleanup = new Cleanup();
    private Fallback fallback = new Fallback();
    private TimeoutRecovery timeoutRecovery = new TimeoutRecovery();

    @Data
    public static class Kafka {
        private String bootstrapServers = System.getenv().getOrDefault("KAFKA_BOOTSTRAP_SERVERS", "localhost:9092");
        private String topic = System.getenv().getOrDefault("KAFKA_TOPIC", "eventagent-input");
        private String groupId = System.getenv().getOrDefault("KAFKA_GROUP_ID", "eventagent-group");
        private int partitionCount = Integer.parseInt(System.getenv().getOrDefault("KAFKA_PARTITION_COUNT", "3"));
        private int consumerBatchSize = Integer.parseInt(System.getenv().getOrDefault("KAFKA_CONSUMER_BATCH_SIZE", "10"));
        private int maxPollRecords = Integer.parseInt(System.getenv().getOrDefault("KAFKA_MAX_POLL_RECORDS", "100"));
    }

    @Data
    public static class Worker {
        private int count = Integer.parseInt(System.getenv().getOrDefault("WORKER_COUNT", "5"));
        private int heartbeatIntervalSeconds = Integer.parseInt(System.getenv().getOrDefault("WORKER_HEARTBEAT_SECONDS", "10"));
        private int heartbeatTimeoutSeconds = Integer.parseInt(System.getenv().getOrDefault("WORKER_TIMEOUT_SECONDS", "60"));
        private int maxProcessingMinutes = Integer.parseInt(System.getenv().getOrDefault("WORKER_MAX_MINUTES", "30"));
    }

    @Data
    public static class Backpressure {
        private int threshold = Integer.parseInt(System.getenv().getOrDefault("BACKPRESSURE_THRESHOLD", "1000"));
        private int resumeThreshold = Integer.parseInt(System.getenv().getOrDefault("BACKPRESSURE_RESUME", "500"));
    }

    @Data
    public static class Retry {
        private int maxRetry = Integer.parseInt(System.getenv().getOrDefault("MAX_RETRY", "3"));
        private long initialBackoffMillis = Long.parseLong(System.getenv().getOrDefault("RETRY_BACKOFF_MILLIS", "1000"));
        private double backoffMultiplier = Double.parseDouble(System.getenv().getOrDefault("RETRY_BACKOFF_MULTIPLIER", "2.0"));
    }

    @Data
    public static class Cleanup {
        private boolean enabled = Boolean.parseBoolean(System.getenv().getOrDefault("CLEANUP_ENABLED", "true"));
        private int retentionDays = Integer.parseInt(System.getenv().getOrDefault("RETENTION_DAYS", "7"));
        private String cron = System.getenv().getOrDefault("CLEANUP_CRON", "0 0 2 * * ?");
    }

    @Data
    public static class Fallback {
        private int initialDelaySeconds = Integer.parseInt(System.getenv().getOrDefault("FALLBACK_INITIAL_DELAY", "60"));
        private int fixedDelaySeconds = Integer.parseInt(System.getenv().getOrDefault("FALLBACK_FIXED_DELAY", "30"));
    }

    @Data
    public static class TimeoutRecovery {
        private int initialDelaySeconds = Integer.parseInt(System.getenv().getOrDefault("TIMEOUT_RECOVERY_INITIAL_DELAY", "120"));
        private int intervalSeconds = Integer.parseInt(System.getenv().getOrDefault("TIMEOUT_RECOVERY_INTERVAL", "60"));
    }
}
