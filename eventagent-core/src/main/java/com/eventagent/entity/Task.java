package com.eventagent.entity;

import com.baomidou.mybatisplus.annotation.*;
import com.eventagent.enums.TaskStatus;
import lombok.Data;

import java.time.LocalDateTime;
import java.util.Map;

@Data
@TableName("task")
public class Task {

    @TableId(type = IdType.AUTO)
    private Long taskId;

    private String bizKey;

    private String topic;

    private Integer partition;

    private Long offset;

    private TaskStatus status;

    private String workerId;

    private LocalDateTime lockedAt;

    private LocalDateTime heartbeatAt;

    private Integer retryCount;

    private Integer maxRetry;

    @TableField(typeHandler = com.eventagent.config.MyBatisPlusConfig.JsonbTypeHandler.class)
    private Map<String, Object> payload;

    private String lastError;

    private LocalDateTime createdAt;

    private LocalDateTime updatedAt;

    @Version
    private Integer version;
}
