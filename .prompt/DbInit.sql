CREATE TABLE task (
                      task_id         BIGSERIAL PRIMARY KEY,

    -- 业务唯一键（可选，但强烈推荐，用于去重 / 幂等）
                      biz_key         TEXT,

    -- Kafka 相关信息（可选，用于排查、回溯）
                      topic           TEXT,
                      partition       INT,
                      offset          BIGINT,

    -- 任务状态
                      status          TEXT NOT NULL
                          CHECK (status IN ('PENDING', 'RUNNING', 'SUCCESS', 'FAILED')),

    -- 被哪个 worker 抢到（逻辑标识，不要求真实存活）
                      worker_id       TEXT,

    -- 抢占 / 执行时间控制
                      locked_at       TIMESTAMPTZ,
                      heartbeat_at    TIMESTAMPTZ,

    -- 重试控制
                      retry_count     INT NOT NULL DEFAULT 0,
                      max_retry       INT NOT NULL DEFAULT 3,

    -- 业务负载（SSE 请求参数等）
                      payload         JSONB NOT NULL,

    -- 错误信息
                      last_error      TEXT,

    -- 时间戳
                      created_at      TIMESTAMPTZ NOT NULL DEFAULT now(),
                      updated_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 抢任务用（最关键）
CREATE INDEX idx_task_pending
    ON task (status, created_at)
    WHERE status = 'PENDING';

-- RUNNING 任务超时回收
CREATE INDEX idx_task_running_timeout
    ON task (status, heartbeat_at)
    WHERE status = 'RUNNING';