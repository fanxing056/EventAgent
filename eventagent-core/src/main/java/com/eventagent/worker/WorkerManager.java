package com.eventagent.worker;

import com.eventagent.config.EventAgentProperties;
import com.eventagent.service.TaskClaimService;
import com.eventagent.service.TaskService;
import com.eventagent.util.WorkerIdGenerator;
import com.eventagent.worker.sse.SseClient;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Component;

import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicInteger;

@Slf4j
@Component
public class WorkerManager {

    private final TaskClaimService claimService;
    private final TaskService taskService;
    private final SseClient sseClient;
    private final EventAgentProperties properties;
    private final CompletionDrivenTrigger completionTrigger;

    private final String workerId = WorkerIdGenerator.generate();
    private final ThreadPoolExecutor workerPool;
    private final ScheduledExecutorService heartbeatScheduler;
    private final AtomicInteger activeWorkers = new AtomicInteger(0);

    public WorkerManager(TaskClaimService claimService,
                        TaskService taskService,
                        SseClient sseClient,
                        EventAgentProperties properties,
                        CompletionDrivenTrigger completionTrigger) {
        this.claimService = claimService;
        this.taskService = taskService;
        this.sseClient = sseClient;
        this.properties = properties;
        this.completionTrigger = completionTrigger;

        this.workerPool = new ThreadPoolExecutor(
                0,
                100,
                60L, TimeUnit.SECONDS,
                new LinkedBlockingQueue<>(),
                new ThreadFactory() {
                    private final AtomicInteger counter = new AtomicInteger(0);

                    @Override
                    public Thread newThread(Runnable r) {
                        return new Thread(r, "task-worker-" + counter.incrementAndGet());
                    }
                },
                new ThreadPoolExecutor.CallerRunsPolicy()
        );

        this.heartbeatScheduler = Executors.newSingleThreadScheduledExecutor(r -> {
            Thread t = new Thread(r, "heartbeat-scheduler");
            t.setDaemon(true);
            return t;
        });
    }

    public int startWorkers(int count) {
        int started = 0;
        int maxWorkers = properties.getWorker().getCount();

        for (int i = 0; i < count && activeWorkers.get() < maxWorkers; i++) {
            com.eventagent.entity.Task task = claimService.claimTask(workerId);

            if (task == null) {
                log.debug("No tasks available for worker {}", workerId);
                break;
            }

            TaskWorker worker = new TaskWorker(
                    task.getTaskId(), workerId, claimService, sseClient,
                    taskService, properties, heartbeatScheduler
            );

            workerPool.execute(() -> {
                activeWorkers.incrementAndGet();
                try {
                    worker.run();
                } finally {
                    activeWorkers.decrementAndGet();
                    completionTrigger.onWorkerComplete();
                }
            });

            started++;
        }

        if (started > 0) {
            log.info("Started {} workers (active: {})", started, activeWorkers.get());
        }

        return started;
    }

    public int getAvailableWorkerSlots() {
        return properties.getWorker().getCount() - activeWorkers.get();
    }

    public int getActiveWorkerCount() {
        return activeWorkers.get();
    }

    public String getWorkerId() {
        return workerId;
    }

    public void shutdown() {
        log.info("Shutting down worker manager");
        workerPool.shutdown();
        heartbeatScheduler.shutdown();
        try {
            if (!workerPool.awaitTermination(30, TimeUnit.SECONDS)) {
                workerPool.shutdownNow();
            }
            if (!heartbeatScheduler.awaitTermination(10, TimeUnit.SECONDS)) {
                heartbeatScheduler.shutdownNow();
            }
        } catch (InterruptedException e) {
            workerPool.shutdownNow();
            heartbeatScheduler.shutdownNow();
            Thread.currentThread().interrupt();
        }
    }
}
