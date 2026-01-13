package com.eventagent.worker;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.dto.ProcessingResult;
import com.eventagent.entity.Task;
import com.eventagent.enums.TaskStatus;
import com.eventagent.service.TaskClaimService;
import com.eventagent.service.TaskService;
import com.eventagent.worker.sse.SseClient;
import lombok.extern.slf4j.Slf4j;

import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

@Slf4j
public class TaskWorker implements Runnable {

    private final Long taskId;
    private final String workerId;
    private final TaskClaimService claimService;
    private final SseClient sseClient;
    private final TaskService taskService;
    private final EventAgentProperties properties;
    private final ScheduledExecutorService scheduler;

    private volatile boolean running = true;
    private ScheduledFuture<?> heartbeatFuture;

    public TaskWorker(Long taskId, String workerId,
                     TaskClaimService claimService,
                     SseClient sseClient,
                     TaskService taskService,
                     EventAgentProperties properties,
                     ScheduledExecutorService scheduler) {
        this.taskId = taskId;
        this.workerId = workerId;
        this.claimService = claimService;
        this.sseClient = sseClient;
        this.taskService = taskService;
        this.properties = properties;
        this.scheduler = scheduler;
    }

    @Override
    public void run() {
        Task task = null;

        try {
            task = taskService.getById(taskId);

            if (task == null) {
                log.warn("Task {} not found", taskId);
                return;
            }

            log.info("Worker {} processing task {}", workerId, taskId);

            // Start heartbeat
            startHeartbeat();

            // Process SSE call
            ProcessingResult result = sseClient.processSseRequest(task.getPayload());

            // Complete task
            if (result.isSuccess()) {
                claimService.completeTask(taskId, workerId, TaskStatus.SUCCESS, null);
                log.info("Task {} completed successfully", taskId);
            } else {
                handleFailure(task, result.getError());
            }

        } catch (Exception e) {
            log.error("Worker processing error for task {}", taskId, e);
            if (task != null) {
                handleFailure(task, e.getMessage());
            }
        } finally {
            stopHeartbeat();
        }
    }

    private void startHeartbeat() {
        int interval = properties.getWorker().getHeartbeatIntervalSeconds();
        heartbeatFuture = scheduler.scheduleAtFixedRate(() -> {
            if (!claimService.updateHeartbeat(taskId, workerId)) {
                log.warn("Lost ownership of task {}, stopping worker", taskId);
                running = false;
            }
        }, interval, interval, TimeUnit.SECONDS);
    }

    private void stopHeartbeat() {
        if (heartbeatFuture != null) {
            heartbeatFuture.cancel(false);
        }
    }

    private void handleFailure(Task task, String error) {
        log.error("Task {} failed: {}", taskId, error);

        if (task.getRetryCount() < task.getMaxRetry()) {
            taskService.retryTask(task.getTaskId(), error);
        } else {
            claimService.completeTask(taskId, workerId, TaskStatus.FAILED,
                    "Max retries exceeded: " + error);
        }
    }
}
