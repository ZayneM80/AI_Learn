-- ============================================================================
-- 迁移 V2：给 users 表加等级字段（示例模板，真要加字段时 COPY 一份改名成 V2__xxx.sql）
-- 命名规则：V{版本号}__{英文描述}.sql（两个下划线），版本号按顺序递增，不能回退。
-- ============================================================================

-- 例 1：加新字段（带默认值，保证历史数据不报错，不会锁全表 UPDATE）
ALTER TABLE users
    ADD COLUMN IF NOT EXISTS level           INT          NOT NULL DEFAULT 1;

COMMENT ON COLUMN users.level IS '用户等级，根据 total_xp 换算得出，服务端每次答题后同步刷新';

ALTER TABLE users
    ADD COLUMN IF NOT EXISTS title           VARCHAR(50)  NOT NULL DEFAULT '';

COMMENT ON COLUMN users.title IS '荣誉称号，前端显示在昵称旁的小徽章（例如「初学者」「知识达人」）';

-- 例 2：加新索引（提升历史列表 JOIN 性能，一定要加 IF NOT EXISTS 避免重复建报错）
CREATE INDEX IF NOT EXISTS idx_answer_records_user_created
    ON answer_records(user_id, created_at DESC);

-- 例 3：加新的枚举值（用 CHECK 约束更优雅，比 VARCHAR 随便写好）
-- （如果你要给某张表的 status 加新的值，直接在这里 ALTER 加）
-- ALTER TABLE kb_documents
--     ADD CONSTRAINT kb_documents_status_check
--     CHECK (status IN ('processing','ready','failed','archived'));
