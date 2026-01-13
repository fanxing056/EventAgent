package com.eventagent.service;

import com.eventagent.config.EventAgentProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.concurrent.atomic.AtomicBoolean;

@Slf4j
@Service
public class BackpressureService {

    private final TaskService taskService;
    private final EventAgentProperties properties;
    private final AtomicBoolean backpressureActive = new AtomicBoolean(false);

    public BackpressureService(TaskService taskService, EventAgentProperties properties) {
        this.taskService = taskService;
        this.properties = properties;
    }

    public boolean isBackpressureActive() {
        int currentCount = taskService.countPendingAndRunning();
        boolean active = currentCount >= properties.getBackpressure().getThreshold();
        backpressureActive.set(active);

        if (active) {
            log.warn("Backpressure active: {}/{} tasks", currentCount, properties.getBackpressure().getThreshold());
        }

        return active;
    }

    public boolean canResumeConsumer() {
        int currentCount = taskService.countPendingAndRunning();
        boolean canResume = currentCount < properties.getBackpressure().getResumeThreshold();

        if (canResume && backpressureActive.get()) {
            log.info("Backpressure releasing: {}/{} tasks", currentCount, properties.getBackpressure().getResumeThreshold());
            backpressureActive.set(false);
        }

        return canResume;
    }
}
