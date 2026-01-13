package com.eventagent.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.eventagent.entity.Task;
import com.eventagent.enums.TaskStatus;
import org.apache.ibatis.annotations.*;
import org.springframework.stereotype.Repository;

import java.time.LocalDateTime;
import java.util.List;

@Mapper
@Repository
public interface TaskMapper extends BaseMapper<Task> {

    @Select("SELECT * FROM task " +
            "WHERE status = 'PENDING' " +
            "ORDER BY created_at ASC " +
            "LIMIT #{limit} " +
            "FOR UPDATE SKIP LOCKED")
    List<Task> selectNextPendingTask(@Param("limit") int limit);

    @Update("UPDATE task " +
            "SET heartbeat_at = #{heartbeatAt}, updated_at = now() " +
            "WHERE task_id = #{taskId} " +
            "AND worker_id = #{workerId} " +
            "AND status = 'RUNNING' " +
            "AND version = #{version}")
    int updateHeartbeatIfOwner(@Param("taskId") Long taskId,
                              @Param("workerId") String workerId,
                              @Param("heartbeatAt") LocalDateTime heartbeatAt,
                              @Param("version") Integer version);

    @Update("UPDATE task " +
            "SET status = #{status}, " +
            "    worker_id = NULL, " +
            "    last_error = #{error}, " +
            "    updated_at = now() " +
            "WHERE task_id = #{taskId} " +
            "AND worker_id = #{workerId} " +
            "AND version = #{version}")
    int completeTaskIfOwner(@Param("taskId") Long taskId,
                           @Param("workerId") String workerId,
                           @Param("status") TaskStatus status,
                           @Param("error") String error,
                           @Param("version") Integer version);

    @Select("SELECT * FROM task " +
            "WHERE status = 'RUNNING' " +
            "AND heartbeat_at < #{timeoutThreshold} " +
            "ORDER BY heartbeat_at ASC " +
            "LIMIT #{limit}")
    List<Task> selectStuckTasks(@Param("timeoutThreshold") LocalDateTime timeoutThreshold,
                               @Param("limit") int limit);

    @Select("SELECT COUNT(*) FROM task " +
            "WHERE status IN ('PENDING', 'RUNNING')")
    int countPendingAndRunning();

    @Delete("DELETE FROM task " +
            "WHERE status IN ('SUCCESS', 'FAILED') " +
            "AND updated_at < #{cutoffDate} " +
            "LIMIT #{limit}")
    int deleteOldTasks(@Param("cutoffDate") LocalDateTime cutoffDate,
                      @Param("limit") int limit);

    @Update("UPDATE task " +
            "SET status = #{status}, " +
            "    worker_id = #{workerId}, " +
            "    locked_at = #{lockedAt}, " +
            "    heartbeat_at = #{heartbeatAt}, " +
            "    retry_count = #{retryCount}, " +
            "    last_error = #{lastError}, " +
            "    updated_at = now() " +
            "WHERE task_id = #{taskId} " +
            "AND version = #{version}")
    int updateByIdWithVersion(Task task);

    @Update("UPDATE task " +
            "SET status = 'PENDING', " +
            "    worker_id = NULL, " +
            "    locked_at = NULL, " +
            "    heartbeat_at = NULL, " +
            "    retry_count = retry_count + 1, " +
            "    last_error = #{error}, " +
            "    updated_at = now() " +
            "WHERE task_id = #{taskId}")
    int resetToPendingForRetry(@Param("taskId") Long taskId,
                              @Param("error") String error);
}
