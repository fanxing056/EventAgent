package com.eventagent.scheduler;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.entity.Task;
import com.eventagent.enums.TaskStatus;
import com.eventagent.mapper.TaskMapper;
import com.eventagent.util.JitterUtil;
import lombok.extern.slf4j.Slf4j;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;

@Slf4j
@Component
public class TimeoutRecoveryScheduler {

    private final TaskMapper taskMapper;
    private final EventAgentProperties properties;

    public TimeoutRecoveryScheduler(TaskMapper taskMapper, EventAgentProperties properties) {
        this.taskMapper = taskMapper;
        this.properties = properties;
    }

    @Scheduled(
            initialDelayString = "#{${eventagent.timeout-recovery.initial-delay-seconds:120} * 1000 + T(com.eventagent.util.JitterUtil).randomJitter(0.2)}",
            fixedDelayString = "${eventagent.timeout-recovery.interval-seconds:60} * 1000"
    )
    @Transactional
    public void recoverStuckTasks() {
        LocalDateTime timeoutThreshold = LocalDateTime.now()
                .minusSeconds(properties.getWorker().getHeartbeatTimeoutSeconds());

        int batchSize = 100;
        int totalRecovered = 0;

        try {
            while (true) {
                var stuckTasks = taskMapper.selectStuckTasks(timeoutThreshold, batchSize);

                if (stuckTasks.isEmpty()) {
                    break;
                }

                for (Task task : stuckTasks) {
                    task.setStatus(TaskStatus.PENDING);
                    task.setWorkerId(null);
                    task.setLockedAt(null);
                    task.setHeartbeatAt(null);
                    task.setRetryCount(task.getRetryCount() + 1);
                    task.setLastError("Worker timeout - task was stuck");

                    taskMapper.updateById(task);
                    totalRecovered++;
                }

                log.info("Recovered {} stuck tasks (total: {})", stuckTasks.size(), totalRecovered);

                if (stuckTasks.size() < batchSize) {
                    break;
                }
            }

            if (totalRecovered > 0) {
                log.info("Timeout recovery completed: {} tasks recovered", totalRecovered);
            }

        } catch (Exception e) {
            log.error("Error during timeout recovery", e);
        }
    }
}
