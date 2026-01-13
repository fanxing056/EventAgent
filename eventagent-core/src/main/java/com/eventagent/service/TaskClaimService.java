package com.eventagent.service;

import com.eventagent.entity.Task;
import com.eventagent.enums.TaskStatus;
import com.eventagent.mapper.TaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Slf4j
@Service
public class TaskClaimService {

    private final TaskMapper taskMapper;

    public TaskClaimService(TaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Transactional
    public Task claimTask(String workerId) {
        List<Task> tasks = taskMapper.selectNextPendingTask(1);

        if (tasks.isEmpty()) {
            return null;
        }

        Task task = tasks.get(0);

        task.setStatus(TaskStatus.RUNNING);
        task.setWorkerId(workerId);
        task.setLockedAt(LocalDateTime.now());
        task.setHeartbeatAt(LocalDateTime.now());

        int updated = taskMapper.updateByIdWithVersion(task);

        if (updated == 0) {
            log.debug("Failed to claim task {} - version conflict", task.getTaskId());
            return null;
        }

        log.debug("Worker {} claimed task {}", workerId, task.getTaskId());
        return task;
    }

    @Transactional
    public boolean updateHeartbeat(Long taskId, String workerId) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            return false;
        }

        int updated = taskMapper.updateHeartbeatIfOwner(
                taskId, workerId, LocalDateTime.now(), task.getVersion()
        );

        if (updated == 0) {
            log.warn("Heartbeat failed for task {} - no longer owned by {}", taskId, workerId);
            return false;
        }

        return true;
    }

    @Transactional
    public boolean completeTask(Long taskId, String workerId, TaskStatus status, String error) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            log.warn("Task not found for completion: {}", taskId);
            return false;
        }

        int updated = taskMapper.completeTaskIfOwner(taskId, workerId, status, error, task.getVersion());

        if (updated == 0) {
            log.warn("Failed to complete task {} - no longer owned by {}", taskId, workerId);
            return false;
        }

        log.info("Task {} completed with status: {}", taskId, status);
        return true;
    }
}
