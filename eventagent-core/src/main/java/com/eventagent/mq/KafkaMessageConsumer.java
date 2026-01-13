package com.eventagent.mq;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.service.BackpressureService;
import lombok.extern.slf4j.Slf4j;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.kafka.annotation.KafkaListener;
import org.springframework.kafka.config.KafkaListenerEndpointRegistry;
import org.springframework.kafka.support.Acknowledgment;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class KafkaMessageConsumer {

    @Autowired
    private KafkaMessageHandler messageHandler;

    @Autowired
    private BackpressureService backpressureService;

    @Autowired
    private KafkaListenerEndpointRegistry kafkaRegistry;

    @Autowired
    private EventAgentProperties properties;

    private boolean paused = false;

    @KafkaListener(
            topics = "${eventagent.kafka.topic}",
            groupId = "${eventagent.kafka.group-id}",
            containerFactory = "kafkaListenerContainerFactory"
    )
    public void consume(List<ConsumerRecord<String, String>> records, Acknowledgment acknowledgment) {
        try {
            if (backpressureService.isBackpressureActive()) {
                log.warn("Backpressure active, pausing consumer");
                pauseConsumer();
                acknowledgment.acknowledge();
                return;
            }

            for (ConsumerRecord<String, String> record : records) {
                messageHandler.handleMessage(record.value(),
                        record.topic(), record.partition(), record.offset());
            }

            acknowledgment.acknowledge();

        } catch (Exception e) {
            log.error("Error consuming Kafka messages", e);
            throw e;
        }
    }

    @Scheduled(fixedDelay = 10000)
    public void checkBackpressure() {
        boolean shouldPause = backpressureService.isBackpressureActive();

        if (shouldPause && !paused) {
            pauseConsumer();
        } else if (!shouldPause && paused && backpressureService.canResumeConsumer()) {
            resumeConsumer();
        }
    }

    private void pauseConsumer() {
        if (!paused) {
            kafkaRegistry.getListenerContainer("kafkaListenerContainerFactory").pause();
            paused = true;
            log.info("Kafka consumer paused due to backpressure");
        }
    }

    private void resumeConsumer() {
        if (paused) {
            kafkaRegistry.getListenerContainer("kafkaListenerContainerFactory").resume();
            paused = false;
            log.info("Kafka consumer resumed");
        }
    }
}
