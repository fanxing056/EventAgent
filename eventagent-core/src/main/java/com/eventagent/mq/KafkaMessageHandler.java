package com.eventagent.mq;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.entity.Task;
import com.eventagent.service.TaskService;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.Map;

@Slf4j
@Component
public class KafkaMessageHandler {

    private final TaskService taskService;
    private final EventAgentProperties properties;
    private final ObjectMapper objectMapper;

    public KafkaMessageHandler(TaskService taskService, EventAgentProperties properties) {
        this.taskService = taskService;
        this.properties = properties;
        this.objectMapper = new ObjectMapper();
    }

    public void handleMessage(String message, String topic, int partition, long offset) {
        try {
            Map<String, Object> payload = parseMessage(message);

            Task task = taskService.createTask(
                    null, // bizKey
                    topic,
                    partition,
                    offset,
                    payload,
                    properties.getRetry().getMaxRetry()
            );

            log.debug("Created task {} from Kafka message (topic: {}, partition: {}, offset: {})",
                    task.getTaskId(), topic, partition, offset);

        } catch (Exception e) {
            log.error("Error handling Kafka message (topic: {}, partition: {}, offset: {})",
                    topic, partition, offset, e);
            throw new RuntimeException("Failed to process Kafka message", e);
        }
    }

    private Map<String, Object> parseMessage(String message) {
        try {
            return objectMapper.readValue(message,
                    new com.fasterxml.jackson.core.type.TypeReference<Map<String, Object>>() {});
        } catch (Exception e) {
            // If JSON parsing fails, treat the entire message as payload
            return Map.of("message", message, "raw", true);
        }
    }
}
