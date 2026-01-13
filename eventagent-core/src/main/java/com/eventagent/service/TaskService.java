package com.eventagent.service;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.eventagent.entity.Task;
import com.eventagent.enums.TaskStatus;
import com.eventagent.mapper.TaskMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Map;

@Slf4j
@Service
public class TaskService extends ServiceImpl<TaskMapper, Task> {

    private final TaskMapper taskMapper;

    public TaskService(TaskMapper taskMapper) {
        this.taskMapper = taskMapper;
    }

    @Transactional
    public Task createTask(String bizKey, String topic, Integer partition, Long offset,
                          Map<String, Object> payload, Integer maxRetry) {
        Task task = new Task();
        task.setBizKey(bizKey);
        task.setTopic(topic);
        task.setPartition(partition);
        task.setOffset(offset);
        task.setStatus(TaskStatus.PENDING);
        task.setRetryCount(0);
        task.setMaxRetry(maxRetry != null ? maxRetry : 3);
        task.setPayload(payload);
        task.setCreatedAt(LocalDateTime.now());
        task.setUpdatedAt(LocalDateTime.now());

        taskMapper.insert(task);
        log.debug("Created task: {}", task.getTaskId());
        return task;
    }

    @Transactional
    public boolean retryTask(Long taskId, String error) {
        Task task = taskMapper.selectById(taskId);
        if (task == null) {
            log.warn("Task not found for retry: {}", taskId);
            return false;
        }

        if (task.getRetryCount() >= task.getMaxRetry()) {
            log.warn("Task {} already exceeded max retry count", taskId);
            return false;
        }

        int updated = taskMapper.resetToPendingForRetry(taskId, error);
        if (updated > 0) {
            log.info("Task {} reset to PENDING for retry (attempt {})", taskId, task.getRetryCount() + 1);
        }
        return updated > 0;
    }

    public int countPendingAndRunning() {
        return taskMapper.countPendingAndRunning();
    }
}
