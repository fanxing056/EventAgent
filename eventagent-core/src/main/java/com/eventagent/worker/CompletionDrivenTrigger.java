package com.eventagent.worker;

import com.eventagent.config.EventAgentProperties;
import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationListener;
import org.springframework.context.event.ContextRefreshedEvent;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class CompletionDrivenTrigger implements ApplicationListener<ContextRefreshedEvent> {

    private final WorkerManager workerManager;
    private final EventAgentProperties properties;

    public CompletionDrivenTrigger(WorkerManager workerManager, EventAgentProperties properties) {
        this.workerManager = workerManager;
        this.properties = properties;
    }

    @Override
    public void onApplicationEvent(ContextRefreshedEvent event) {
        log.info("Application started, triggering initial workers");
        triggerWorkers();
    }

    public void onWorkerComplete() {
        triggerWorkers();
    }

    private void triggerWorkers() {
        int availableSlots = workerManager.getAvailableWorkerSlots();

        if (availableSlots > 0) {
            workerManager.startWorkers(availableSlots);
        }
    }
}
