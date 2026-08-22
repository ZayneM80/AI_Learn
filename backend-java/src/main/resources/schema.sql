-- ============================================================================
-- Zayne AI 闯关学习 - 数据库 schema（PostgreSQL + pgvector 版）
-- 启动时自动执行。
-- ============================================================================

-- pgvector 扩展（RAG 向量存储必需）
CREATE EXTENSION IF NOT EXISTS vector;

-- ---------------------------------------------------------------------------
-- users：用户表
-- 改动：原 openid 唯一 → username 唯一（账号密码登录），openid 可空保留备第三方登录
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
-- LangChain4j PgVectorEmbeddingStore 自动管理 embeddings 表
-- （存储 RAG 文档分块向量，含 doc_id/user_id metadata 过滤）
-- 由 LangChain4j 首次运行时自动 CREATE TABLE IF NOT EXISTS，这里无需手动建。
-- ---------------------------------------------------------------------------
