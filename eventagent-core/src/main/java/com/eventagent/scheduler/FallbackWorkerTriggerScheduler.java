package com.eventagent.scheduler;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.worker.WorkerManager;
import com.eventagent.util.JitterUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@Slf4j
@Component
public class FallbackWorkerTriggerScheduler {

    private final WorkerManager workerManager;
    private final EventAgentProperties properties;

    public FallbackWorkerTriggerScheduler(WorkerManager workerManager, EventAgentProperties properties) {
        this.workerManager = workerManager;
        this.properties = properties;
    }

    @Scheduled(
            initialDelayString = "#{${eventagent.fallback.initial-delay-seconds:60} * 1000 + T(com.eventagent.util.JitterUtil).randomJitter(0.2)}",
            fixedDelayString = "${eventagent.fallback.fixed-delay-seconds:30} * 1000"
    )
    public void triggerWorkersWithJitter() {
        try {
            int availableSlots = workerManager.getAvailableWorkerSlots();

            if (availableSlots > 0) {
                int started = workerManager.startWorkers(availableSlots);
                if (started > 0) {
                    log.debug("Fallback trigger started {} workers", started);
                }
            }
        } catch (Exception e) {
            log.error("Error in fallback worker trigger", e);
        }
    }
}
