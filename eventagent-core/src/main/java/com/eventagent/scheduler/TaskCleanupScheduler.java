package com.eventagent.scheduler;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.mapper.TaskMapper;
import com.eventagent.util.JitterUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
@ConditionalOnProperty(
        name = "eventagent.cleanup.enabled",
        havingValue = "true",
        matchIfMissing = true
)
public class TaskCleanupScheduler {

    private final TaskMapper taskMapper;
    private final EventAgentProperties properties;

    public TaskCleanupScheduler(TaskMapper taskMapper, EventAgentProperties properties) {
        this.taskMapper = taskMapper;
        this.properties = properties;
    }

    @Scheduled(
            initialDelayString = "#{300 * 1000 + T(com.eventagent.util.JitterUtil).randomJitter(0.2)}",
            cron = "${eventagent.cleanup.cron:0 0 2 * * ?}"
    )
    @Transactional
    public void cleanupOldTasks() {
        LocalDateTime cutoffDate = LocalDateTime.now()
                .minusDays(properties.getCleanup().getRetentionDays());

        int batchSize = 1000;
        int totalDeleted = 0;

        try {
            while (true) {
                int deleted = taskMapper.deleteOldTasks(cutoffDate, batchSize);

                if (deleted == 0) {
                    break;
                }

                totalDeleted += deleted;
                log.info("Deleted {} old tasks (total: {})", deleted, totalDeleted);

                if (deleted < batchSize) {
                    break;
                }

                Thread.sleep(100);
            }

            if (totalDeleted > 0) {
                log.info("Cleanup completed: {} tasks deleted", totalDeleted);
            }

        } catch (Exception e) {
            log.error("Error during task cleanup", e);
        }
    }
}
