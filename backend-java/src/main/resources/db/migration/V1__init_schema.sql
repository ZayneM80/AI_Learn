-- ============================================================================
-- Zayne AI 闯关学习 - 数据库迁移 V1
-- 文件名规则（严格遵守！Flyway 按文件名解析版本）：
--   V{整数版本号}__{描述}.sql   ← 中间是 两个 下划线！
--   例子：V2__add_level_to_users.sql
--         V3__add_status_to_quiz_sessions.sql
--
-- 作用：
--   · 新同学的空数据库 → Flyway 会从头到尾执行（V1 → V2 → V3 ...）
--   · 老同事已经通过 schema.sql 跑过的数据库 → Flyway 自动 baseline 为 V1（见 application.yml）
--     不会重复执行 V1，直接从 V2 开始检查，平滑过渡无需手动处理。
--
-- ❌ 禁止：改 V1/V2 等已经提交的迁移文件！
--    如果发现之前的字段写错了、要加索引 → 新增一个更高版本的 V4__xxx.sql，
--    写 ALTER 语句。因为同事本地的 flyway_schema_history 里已经记录了 V1/V2/V3 已执行，
--    你修改了他们也不会重跑。
-- ============================================================================

-- pgvector 扩展（RAG 向量存储必需）
CREATE EXTENSION IF NOT EXISTS vector;

-- ---------------------------------------------------------------------------
-- users：用户表
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS users (
    id          BIGSERIAL PRIMARY KEY,
    openid      VARCHAR(64),                              -- 可空，预留微信/第三方登录
    username    VARCHAR(64) NOT NULL,                     -- 网页版账号密码登录用
    password    VARCHAR(100) NOT NULL,                    -- BCrypt 加密
    nickname    VARCHAR(100) NOT NULL DEFAULT '学习者',
    avatar_url  VARCHAR(500) NOT NULL DEFAULT '',
    total_xp    INT NOT NULL DEFAULT 0,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);
CREATE UNIQUE INDEX IF NOT EXISTS uk_users_username ON users(username);
CREATE UNIQUE INDEX IF NOT EXISTS uk_users_openid ON users(openid) WHERE openid IS NOT NULL;

-- ---------------------------------------------------------------------------
-- quiz_sessions：题库会话
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS quiz_sessions (
    id              BIGSERIAL PRIMARY KEY,
    quiz_id         VARCHAR(64) NOT NULL,
    user_id         BIGINT,
    title           VARCHAR(255) NOT NULL,
    summary         TEXT,
    user_input      TEXT,
    questions_json  JSONB NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_quiz_sessions_quiz_id UNIQUE (quiz_id)
);
CREATE INDEX IF NOT EXISTS idx_quiz_sessions_user_id ON quiz_sessions(user_id);
CREATE INDEX IF NOT EXISTS idx_quiz_sessions_created_at ON quiz_sessions(created_at);

-- ---------------------------------------------------------------------------
-- answer_records：答题记录
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS answer_records (
    id              BIGSERIAL PRIMARY KEY,
    quiz_id         VARCHAR(64) NOT NULL,
    user_id         BIGINT,
    records_json    JSONB NOT NULL,
    total_questions INT NOT NULL,
    correct_count   INT NOT NULL,
    accuracy        DECIMAL(5,2) NOT NULL,
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_answer_records_quiz_id UNIQUE (quiz_id)
);
CREATE INDEX IF NOT EXISTS idx_answer_records_user_id ON answer_records(user_id);
CREATE INDEX IF NOT EXISTS idx_answer_records_created_at ON answer_records(created_at);

-- ---------------------------------------------------------------------------
-- reports：复盘报告
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS reports (
    id          BIGSERIAL PRIMARY KEY,
    quiz_id     VARCHAR(64) NOT NULL,
    user_id     BIGINT,
    report_json JSONB NOT NULL,
    created_at  TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_reports_quiz_id UNIQUE (quiz_id)
);
CREATE INDEX IF NOT EXISTS idx_reports_user_id ON reports(user_id);
CREATE INDEX IF NOT EXISTS idx_reports_created_at ON reports(created_at);

-- ---------------------------------------------------------------------------
-- quiz_tasks：异步出题任务（状态机 pending→running→completed/failed）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS quiz_tasks (
    id              BIGSERIAL PRIMARY KEY,
    task_id         VARCHAR(64) NOT NULL,
    user_id         BIGINT,
    status          VARCHAR(20) NOT NULL DEFAULT 'pending',  -- pending/running/completed/failed
    user_input      TEXT NOT NULL,
    question_count  INT NOT NULL DEFAULT 5,
    difficulty      VARCHAR(10) NOT NULL DEFAULT 'mixed',
    result_json     JSONB,
    error_message   VARCHAR(500),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_quiz_tasks_task_id UNIQUE (task_id)
);
CREATE INDEX IF NOT EXISTS idx_quiz_tasks_user_id ON quiz_tasks(user_id);
CREATE INDEX IF NOT EXISTS idx_quiz_tasks_status ON quiz_tasks(status);

-- ---------------------------------------------------------------------------
-- kb_documents：知识库文档（RAG）
-- ---------------------------------------------------------------------------
CREATE TABLE IF NOT EXISTS kb_documents (
    id              BIGSERIAL PRIMARY KEY,
    doc_id          VARCHAR(64) NOT NULL,
    user_id         BIGINT NOT NULL,
    file_name       VARCHAR(255) NOT NULL,
    file_type       VARCHAR(20) NOT NULL,
    file_size       INT NOT NULL,
    status          VARCHAR(20) NOT NULL DEFAULT 'processing',  -- processing/ready/failed
    chunk_count     INT NOT NULL DEFAULT 0,
    error_message   VARCHAR(500),
    created_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at      TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    CONSTRAINT uk_kb_documents_doc_id UNIQUE (doc_id)
);
CREATE INDEX IF NOT EXISTS idx_kb_documents_user_id ON kb_documents(user_id);

-- ---------------------------------------------------------------------------
-- LangChain4j PgVectorEmbeddingStore 自动管理 embeddings 表（不要在这里写）
-- （存储 RAG 文档分块向量，含 doc_id/user_id metadata 过滤）
-- ---------------------------------------------------------------------------
