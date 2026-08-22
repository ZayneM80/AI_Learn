-- ============================================================================
-- Zayne AI - V3 迁移（多用户安全与存储对齐 · MIT 开源必需）
--
-- 执行内容（按顺序，都是幂等的，重复执行不会报错）：
--   1. kb_documents 补 3 个「存储对齐」字段：storage_path / storage_size_bytes / original_sha256
--      （目的：文件路径真实归属谁、多大、hash 秒传，全部持久化，不再依赖内存或隐式约定）
--   2. users 表 avatar_url 加安全 CHECK（防止 XSS 写入 <script> 或非法路径穿越）
--   3. 4 张 quiz_* 表加「(quiz_id, user_id) 联合唯一」，把原来的「单 quiz_id 唯一」替换掉
--      （目的：防止应用层 bug 时 A 用户覆盖写入 B 用户同 quiz_id 的答题/报告）
--   4. quiz_tasks.user_id 改成 NOT NULL + 外键 ON DELETE CASCADE
--   5. 5 张业务表 + kb_documents 启用 PostgreSQL ROW LEVEL SECURITY（RLS 硬兜底）
--      即使应用层漏写 WHERE user_id=?，数据库也只返回当前 user_id 的行
--   6. 辅助函数 current_app_user() + 5 张表 POLICY（owner_only）
--
-- 老数据库平滑过渡说明：
--   · 所有 DDL 都用 IF NOT EXISTS / IF EXISTS，不会和你现在的数据冲突
--   · 如果同一个 quiz_id 真的已经有多个 user_id 冲突了（极早期 BUG 才会出现），
--     唯一约束创建会报错，修复见 docs/多用户隔离与文件存储方案.md「五、迁移手册」
-- ============================================================================

-- ---------------------------------------------------------------------------
-- 1. kb_documents 补存储三字段 + 秒传索引
-- ---------------------------------------------------------------------------
ALTER TABLE kb_documents
    ADD COLUMN IF NOT EXISTS storage_path       VARCHAR(500) NOT NULL DEFAULT '',
    ADD COLUMN IF NOT EXISTS storage_size_bytes BIGINT       NOT NULL DEFAULT 0,
    ADD COLUMN IF NOT EXISTS original_sha256    CHAR(64)     NOT NULL DEFAULT '';

COMMENT ON COLUMN kb_documents.storage_path       IS '磁盘相对 data 根目录的真实路径，如 users/1/kb/doc_abc/original.pdf，Service 删除文件时直接用';
COMMENT ON COLUMN kb_documents.storage_size_bytes IS '原始文件字节数，前端显示大小 & 用户配额控制 & 清理日志统计节省空间';
COMMENT ON COLUMN kb_documents.original_sha256    IS '原始文件 SHA-256（小写 hex），同一个用户重复上传同一文件时秒传复用 storage_path';

-- 秒传加速：(user_id, original_sha256) 唯一 → 同一用户同一文件不会占 2 份磁盘
CREATE UNIQUE INDEX IF NOT EXISTS uk_kb_user_sha
    ON kb_documents(user_id, original_sha256)
    WHERE original_sha256 <> '';

-- 清理 Job 用：扫磁盘时要反查「这个路径在不在数据库白名单里」
CREATE INDEX IF NOT EXISTS idx_kb_storage_path ON kb_documents(storage_path)
    WHERE storage_path <> '';

-- ---------------------------------------------------------------------------
-- 2. users.avatar_url 安全约束
-- ---------------------------------------------------------------------------
DO $$
BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'users_avatar_prefix_check') THEN
        ALTER TABLE users
            ADD CONSTRAINT users_avatar_prefix_check
            CHECK (avatar_url = '' OR avatar_url LIKE '/uploads/%' OR avatar_url LIKE 'https://%' OR avatar_url LIKE 'http://%');
    END IF;
END $$;

COMMENT ON CONSTRAINT users_avatar_prefix_check ON users
    IS '头像只能是本地静态映射地址 /uploads/... 或 http(s) 外链，禁止 javascript: / data: / 相对路径穿越等 XSS 风险写法';

-- 头像 URL 反查索引（清理 Job 判断某个 png 在不在用户头像白名单）
CREATE INDEX IF NOT EXISTS idx_users_avatar_url ON users(avatar_url) WHERE avatar_url <> '';

-- ---------------------------------------------------------------------------
-- 3. 4 张 quiz 表：去掉「单 quiz_id 唯一」→ 改成「(quiz_id, user_id) 联合唯一」
--    （PostgreSQL 不能直接 ALTER 改 UK，我们先 DROP 旧的再 ADD 新的）
-- ---------------------------------------------------------------------------

-- quiz_sessions
DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_quiz_sessions_quiz_id') THEN
        ALTER TABLE quiz_sessions DROP CONSTRAINT uk_quiz_sessions_quiz_id;
    END IF;
END $$;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_quiz_sessions_quiz_user') THEN
        ALTER TABLE quiz_sessions ADD CONSTRAINT uk_quiz_sessions_quiz_user UNIQUE (quiz_id, user_id);
    END IF;
END $$;
ALTER TABLE quiz_sessions ALTER COLUMN user_id SET NOT NULL;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_quiz_sessions_user') THEN
        ALTER TABLE quiz_sessions ADD CONSTRAINT fk_quiz_sessions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
    END IF;
END $$;

-- answer_records
DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_answer_records_quiz_id') THEN
        ALTER TABLE answer_records DROP CONSTRAINT uk_answer_records_quiz_id;
    END IF;
END $$;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_answer_records_quiz_user') THEN
        ALTER TABLE answer_records ADD CONSTRAINT uk_answer_records_quiz_user UNIQUE (quiz_id, user_id);
    END IF;
END $$;
ALTER TABLE answer_records ALTER COLUMN user_id SET NOT NULL;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_answer_records_user') THEN
        ALTER TABLE answer_records ADD CONSTRAINT fk_answer_records_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
    END IF;
END $$;

-- reports
DO $$ BEGIN
    IF EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_reports_quiz_id') THEN
        ALTER TABLE reports DROP CONSTRAINT uk_reports_quiz_id;
    END IF;
END $$;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'uk_reports_quiz_user') THEN
        ALTER TABLE reports ADD CONSTRAINT uk_reports_quiz_user UNIQUE (quiz_id, user_id);
    END IF;
END $$;
ALTER TABLE reports ALTER COLUMN user_id SET NOT NULL;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_reports_user') THEN
        ALTER TABLE reports ADD CONSTRAINT fk_reports_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
    END IF;
END $$;

-- quiz_tasks：保留单 task_id 唯一，强制 user_id NOT NULL + FK CASCADE
ALTER TABLE quiz_tasks ALTER COLUMN user_id SET NOT NULL;
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_quiz_tasks_user') THEN
        ALTER TABLE quiz_tasks ADD CONSTRAINT fk_quiz_tasks_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
    END IF;
END $$;

-- kb_documents：V1 已经 user_id NOT NULL，这里仅加 FK CASCADE
DO $$ BEGIN
    IF NOT EXISTS (SELECT 1 FROM pg_constraint WHERE conname = 'fk_kb_documents_user') THEN
        ALTER TABLE kb_documents ADD CONSTRAINT fk_kb_documents_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE;
    END IF;
END $$;

-- ---------------------------------------------------------------------------
-- 4. PostgreSQL ROW LEVEL SECURITY（终极兜底 · 即使应用漏写 WHERE 也只看自己的行）
--
-- 工作方式：
--   Spring 每次请求从 JWT 解析出 userId 后，
--   在拿到的 JDBC Connection 上执行 SET LOCAL app.current_user_id = '123'；
--   然后下面 5 条 POLICY 自动让该连接的所有 SELECT/INSERT/UPDATE/DELETE 只能碰到
--   user_id = current_app_user() 的行（B 的行物理上就不可见）。
--
-- 注意：
--   · 超级用户（postgres）默认 BYPASSRLS，我们日常用的 app 连接角色必须是 NOSUPERUSER + NOBYPASSRLS。
--   · 迁移工具/后台脚本如果真的需要全表扫（比如清理 Job 统计所有用户磁盘用量），
--     用 SET app.current_user_id = NULL 之后 POLICY 会返回 0 行，此时要用独立的 superuser 角色跑。
-- ---------------------------------------------------------------------------

-- 4.1 统一 user_id 读取函数（从 connection 的 session 参数读）
CREATE OR REPLACE FUNCTION current_app_user() RETURNS BIGINT AS $$
    SELECT NULLIF(current_setting('app.current_user_id', true), '')::BIGINT;
$$ LANGUAGE sql STABLE SECURITY DEFINER;

REVOKE ALL ON FUNCTION current_app_user() FROM PUBLIC;
GRANT  EXECUTE ON FUNCTION current_app_user() TO PUBLIC;   -- 所有连接角色（app 用户）都能调用，这是 POLICY 的前提

-- 4.2 启用 5 张表的 RLS
ALTER TABLE quiz_sessions  ENABLE ROW LEVEL SECURITY;
ALTER TABLE answer_records ENABLE ROW LEVEL SECURITY;
ALTER TABLE reports        ENABLE ROW LEVEL SECURITY;
ALTER TABLE quiz_tasks     ENABLE ROW LEVEL SECURITY;
ALTER TABLE kb_documents   ENABLE ROW LEVEL SECURITY;

-- 4.3 每张表的 POLICY：USING（读/改时过滤）+ WITH CHECK（写入时必须满足）
--     FOR ALL = SELECT/INSERT/UPDATE/DELETE 全走这一条
DROP POLICY IF EXISTS quiz_owner_only   ON quiz_sessions;
CREATE POLICY quiz_owner_only   ON quiz_sessions  FOR ALL USING (user_id = current_app_user()) WITH CHECK (user_id = current_app_user());

DROP POLICY IF EXISTS answer_owner_only ON answer_records;
CREATE POLICY answer_owner_only ON answer_records FOR ALL USING (user_id = current_app_user()) WITH CHECK (user_id = current_app_user());

DROP POLICY IF EXISTS report_owner_only ON reports;
CREATE POLICY report_owner_only ON reports        FOR ALL USING (user_id = current_app_user()) WITH CHECK (user_id = current_app_user());

DROP POLICY IF EXISTS task_owner_only   ON quiz_tasks;
CREATE POLICY task_owner_only   ON quiz_tasks     FOR ALL USING (user_id = current_app_user()) WITH CHECK (user_id = current_app_user());

DROP POLICY IF EXISTS kb_owner_only     ON kb_documents;
CREATE POLICY kb_owner_only     ON kb_documents   FOR ALL USING (user_id = current_app_user()) WITH CHECK (user_id = current_app_user());