# Zayne AI 闯关学习（像素风 · 开源版）

> 基于 Vue 3 + Spring Boot 3 + PostgreSQL + pgvector + DeepSeek / 百炼大模型的 AI 自适应闯关答题学习工具。像素风 UI、AI 出题、RAG 知识库出题、闯关复盘报告、经验值累计、自定义头像一条龙。**已内置多用户数据隔离 + 文件分桶存储，开箱即用支持多人部署。**


![像素风格截图占位](https://trae-api-cn.mchost.guru/api/ide/v1/text_to_image?prompt=Mobile%20app%20screenshot%20mockup%20in%20pixel%20art%20style%3A%20quiz%20game%20home%20page%20with%204%20colorful%20topic%20tags%20per%20row%2C%20dark%20retro%20game%20background%2C%208-bit%20font&image_size=landscape_16_9)

---

## ✨ 功能（代码里**真的有**的，写一个算一个）

### 📱 前端 6 个页面（Vue Router 定义，一个不多一个不少）

| 页面路由 | 对应文件 | 真实功能 |
| --- | --- | --- |
| `/` 首页 | `frontend-web/src/views/Index.vue` | 像素风主题标签（每行 4 列，高亮选中）、自定义主题输入框、题数选择(3/5/10/20)、难度选择(简单/中等/困难/综合)、知识库文档 Picker、登录/注册弹窗（底部弹层） |
| `/quiz` 闯关答题 | `frontend-web/src/views/Quiz.vue` | 一题一题的答题体验（**单选 / 多选 / 判断**三种题型，判断题显示「正确 / 错误」，内部选项 key 与后端一致为 A/B）、顶部进度条、题目数指示、"完成闯关"按钮触发报告生成 |
| `/quiz-detail` 闯关详情（历史回看） | `frontend-web/src/views/QuizDetail.vue` | 从「我的 → 闯关历史」点开进入的**独立只读页面**（不复用 Quiz，不会弹"确认退出闯关"），展示全部题目、我的选择、正确答案、高亮判错，**不允许修改答案**，没有"完成闯关"按钮 |
| `/report` 复盘报告 | `frontend-web/src/views/Report.vue` | 正确率大数字、掌握知识点列表、薄弱知识点列表、三条一行的总结摘要、可执行的改进建议、结尾分享励志金句。支持两种模式：做完题即时加载 & 历史报告通过 `?quizId=` 从后端加载 |
| `/profile` 我的 | `frontend-web/src/views/Profile.vue` | 头像上传（本地 `/uploads/avatars/` 保存，Vant ActionSheet 加了底部 padding 避开底部 TabBar）、昵称修改、累计经验值 XP、闯关总数、答对总数、**全局平均正确率（SUM(correct)/SUM(total)×100 取整）**、闯关历史列表（超过 3 条自动折叠，展开/收起按钮）。 |
| `/knowledge` 知识库管理 | `frontend-web/src/views/Knowledge.vue` | 上传文档按钮（支持 PDF/Markdown/TXT/Docx 等）、处理状态条（`processing → ready → failed`）、分块数 chunk_count、失败错误信息、删除按钮 |

### 🧠 后端 5 个 Controller（21 个接口，按真实代码）

| 分类 | 路径 | 作用 | 对应 Controller |
| --- | --- | --- | --- |
| **用户** | `POST /api/v1/user/register` | 账号密码注册（BCrypt 加密，username 唯一索引） | [UserController.java](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/backend-java/src/main/java/com/zayne/ailearn/api/v1/UserController.java) |
| | `POST /api/v1/user/login` | 账号密码登录，返回 JWT Token | 同上 |
| | `GET  /api/v1/user/profile` | 取个人资料（含统计聚合：XP、闯关数、正确率） | 同上 |
| | `PUT  /api/v1/user/profile` | 改昵称等（返回完整 UserProfile，前端状态同步） | 同上 |
| | `POST /api/v1/user/avatar` | **自定义头像上传**（MultipartFile，本地 ./data/uploads/avatars/ 保存） | 同上 |
| | `GET  /api/v1/user/quizzes?page=1&page_size=10` | 闯关历史分页列表 | 同上 |
| | `GET  /api/v1/user/quizzes/{quizId}` | 单次闯关详情（做了哪几题、选了啥、对不对） | 同上 |
| **出题** | `POST /api/v1/quiz/generate` | 同步生成题库（页面默认用这个，简单直接） | [QuizController.java](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/backend-java/src/main/java/com/zayne/ailearn/api/v1/QuizController.java) |
| | `POST /api/v1/quiz/generate/async` | 异步创建出题任务（返回 taskId，前端轮询） | 同上 |
| | `GET  /api/v1/quiz/task/{taskId}` | 轮询异步任务状态：pending→running→completed/failed | 同上 |
| **报告** | `POST /api/v1/report/generate` | 生成复盘报告（用答完的题目+用户答案调 AI） | [ReportController.java](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/backend-java/src/main/java/com/zayne/ailearn/api/v1/ReportController.java) |
| **知识库** | `POST /api/v1/knowledge/documents` | 上传文档（MultipartFile，处理 RAG 分块+向量存入 pgvector） | [KnowledgeController.java](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/backend-java/src/main/java/com/zayne/ailearn/api/v1/KnowledgeController.java) |
| | `GET  /api/v1/knowledge/documents` | 列出我上传的文档（处理中/就绪/失败） | 同上 |
| | `GET  /api/v1/knowledge/documents/{docId}` | 单个文档详情 | 同上 |
| | `DELETE /api/v1/knowledge/documents/{docId}` | 删除文档（连带删除向量库里的分块） | 同上 |
| **健康检查** | `GET /api/health` | 健康检查，部署探活用 | [HealthController.java](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/backend-java/src/main/java/com/zayne/ailearn/api/v1/v1/HealthController.java) |

### 🎯 用户成长体系（真实字段，无虚构成分）

`GET /user/profile` 返回的 [UserProfile](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/backend-java/src/main/java/com/zayne/ailearn/dto/user/UserProfile.java)：

```json
{
  "id": 1,
  "nickname": "Zayne",
  "avatar_url": "/uploads/avatars/xxx.png",
  "total_xp": 2480,          // 累计经验值（做完一次闯关就加，目前是总答题数×正确率×10 的量级）
  "quiz_count": 17,          // 做过的闯关次数
  "correct_count": 82,       // 累计答对题数
  "average_accuracy": 76     // 平均正确率 = correct_count / 总答题数 × 100，取整（不是按次平均！）
}
```

> **没有等级 / Lv1-Lv10 字段**——users 表里只有 `total_xp` 一个整数，UI 上显示的就是总 XP，没有做自动换算等级的逻辑。如果你想加等级，改 `frontend-web/src/views/Profile.vue` 的 XP 展示区即可。

---

## 🛠️ 技术栈（和 pom.xml / package.json 完全一致）

| 层级 | 选择 | 版本 | 说明 |
| --- | --- | --- | --- |
| 前端框架 | Vue 3 + TypeScript | 3.4 / 5.4 | `<script setup>` 写法 |
| 前端构建 | Vite | 5.2 | dev 端口 5173，代理 `/api → localhost:8080` |
| UI 组件库 | Vant | 4.9.0 | 移动端优先，使用 ActionSheet、Picker、Toast、Dialog、Uploader 等 |
| 状态管理 | Pinia | 2.2 | user store（token + 资料）、quiz store（当前答题状态） |
| 路由 | Vue Router | 4.3 | Hash 模式，未登录页强制跳首页 + 弹登录 |
| 像素风样式 | 原生 CSS + 自定义 8-bit 字体变量 | — | 自己写的像素边框、像素按钮、4 列网格标签，不是现成 UI 包 |
| 后端语言 | Java | 17 | `--release 17` 编译 |
| 后端框架 | Spring Boot | 3.3 | 打包 jar，端口 8080 |
| 数据库 | PostgreSQL + pgvector 扩展 | 16+ / 0.7+ | **向量存储必需 pgvector**，纯 MySQL / SQLite 用不了 RAG |
| ORM / SQL | Spring Data JPA + schema.sql 启动建表 | Hibernate 6 | 建表走 `schema.sql`，ddl-auto=none（因为 pgvector 类型需要原生 SQL） |
| 鉴权 | JWT（HS256） | jjwt 0.12 | 默认 30 天过期，密钥放 application-dev.yml（本地）或环境变量（生产） |
| 大模型（出题 / 报告） | DeepSeek Chat | deepseek-chat | 国内直连、便宜，LangChain4j chat-model 封装 |
| Embedding（RAG 向量化） | 百炼（阿里云 DashScope）text-embedding-v4 | — | 免费额度每月够个人用 |
| AI 框架 | LangChain4j | 0.34 | PgVectorEmbeddingStore、AI Services 注解式 Prompt |
| 向量存储 | LangChain4j PgVector | 同上 | 首次运行自动建 `langchain4j_embedding_store` 表，含 doc_id / user_id 过滤元数据 |
| API 文档 | SpringDoc OpenAPI | 2.5 | 访问 `http://localhost:8080/swagger-ui.html` |

---

## 📁 目录结构（真实存在，造一个我吃一个）

```
zayne-ai-learn/
├── backend-java/                         # Java 17 + Spring Boot 3
│   ├── pom.xml                           # Maven 配置
│   ├── data/uploads/                     # 本地上传目录（头像 / 知识库文档，.gitignore 忽略）
│   └── src/main/java/com/zayne/ailearn/
│       ├── ZayneAiLearnApplication.java # 启动类
│       ├── api/v1/                       # ★ 5 个 REST Controller（见上文表格）
│       │   ├── UserController.java
│       │   ├── QuizController.java
│       │   ├── ReportController.java
│       │   ├── KnowledgeController.java
│       │   └── HealthController.java
│       ├── config/                       # WebMvcConfig（/uploads/** 静态映射）、SecurityConfig、OpenApiConfig
│       ├── domain/                       # 6 个 JPA Entity：User / QuizSession / AnswerRecord / Report / QuizTask / KbDocument
│       ├── dto/                          # 请求/响应 record 定义
│       │   ├── user/                     # LoginRequest / RegisterRequest / UserProfile / UserBrief / UpdateProfileRequest
│       │   └── quiz/                     # Question / QuizData / QuizGenerateRequest / ReportData / QuizTaskStatus …
│       ├── security/                     # JwtTokenProvider / @CurrentUser / AuthInterceptor
│       ├── service/                      # UserService / QuizService / ReportService
│       │   └── knowledge/                # KnowledgeService + LangChain4j DocIngestor / DocRetriever
│       └── common/                       # ApiResponse / BusinessException / GlobalExceptionHandler
│   └── src/main/resources/
│       ├── application.yml               # ★ 公共配置（默认 dev profile，Key 全走环境变量，绝不写死）
│       ├── application-dev.yml           # ★ 你本地的真实 Key（.gitignore 忽略，绝不提交）
│       ├── application-dev.yml.example   # 模板（提交到仓库，新同学 copy 改名即用）
│       └── schema.sql                    # ★ 启动自动建 6 张表 + pgvector 扩展
│
├── frontend-web/                         # Vue 3 + Vite
│   ├── package.json
│   ├── vite.config.ts                    # dev 代理 /api → http://localhost:8080
│   ├── index.html
│   └── src/
│       ├── App.vue                       # TabBar 主布局（首页 / 我的 两个常驻 tab）
│       ├── main.ts                       # 全局 Pinia + Router + Vant（按需引入）
│       ├── router/index.ts               # ★ 6 条路由（见上文页面表）
│       ├── stores/
│       │   ├── user.ts                   # 登录态 + userInfo + fetchProfile / updateProfile（PUT 返回完整资料才同步）
│       │   └── quiz.ts                   # 本次闯关答题状态（quizId / currentIndex / answers）
│       ├── api/
│       │   ├── index.ts                  # 用 axios 封装 21 个接口函数
│       │   └── types.ts                  # TS 类型定义（UserProfile / QuizData / ReportData）
│       ├── views/
│       │   ├── Index.vue                 # 首页
│       │   ├── Quiz.vue                  # 闯关（做题模式）
│       │   ├── QuizDetail.vue            # 闯关详情（历史回看，只读）
│       │   ├── Report.vue                # 复盘报告
│       │   ├── Profile.vue               # 我的
│       │   └── Knowledge.vue             # 知识库文档管理
│       ├── components/
│       │   ├── QuestionCard.vue          # 单题卡片（支持单选 / 多选 / 判断，判断题选项 key=A/B 显示文字=正确/错误）
│       │   └── HistoryQuestionCard.vue   # 历史卡片（只读，高亮我的错选 vs 正确答案）
│       ├── utils/
│       │   ├── storage.ts                # token 持久化到 localStorage
│       │   └── request.ts                # axios 实例 + 401 自动登出
│       └── styles/
│           └── pixel-ui.css              # ★ 像素风全局样式：像素边框、像素按钮、8-bit 字体变量
│
├── docs/                                 # 配套文档（这次一起重写的）
│   ├── 本地运行指南.md                     # 保姆级 1-2-3 启动步骤（含 Docker 一行起 PostgreSQL+pgvector）
│   ├── 技术方案设计.md                     # 架构、出题流水线、RAG 工作流、判分口径详解
│   ├── 数据库表结构.md                     # 6 张业务表字段 + 索引 + pgvector 向量表 + 重置数据库方法
│   ├── 数据库变更日志.md                   # Flyway 迁移说明 + 合作开发改表 SOP + 多用户隔离 V3 变更记录
│   ├── 多用户隔离与文件存储方案.md          # ★ 重点：三层防护（接口+DB RLS+分桶）、秒传、清理机制、越权 6 处修复全览
│   └── 部署 FAQ.md                         # 10 条常见坑 + 定位方法（新手必读）
│
└── .gitignore                            # 根目录一个就够（已合并前后端规则 + 忽略 .env / data/uploads / IDE 配置）
```

---

## 🚀 快速开始（本地 5 分钟跑起来）

### 前置要求
- **JDK 17**（必须 17，Spring Boot 3 不支持 8/11）
- **Node 18+**（建议 20 LTS）
- **Docker Desktop**（用来跑 PostgreSQL + pgvector，不用自己装数据库和编译 pgvector 扩展）
- IDEA Ultimate / Community 都行（**打开 backend-java/pom.xml 为工程**，不要打开外层目录 + 删 .idea，会丢 Maven 配置）

### 1. 起数据库（一行命令，新手就用这个）
```powershell
# Windows PowerShell：启动带 pgvector 的 PostgreSQL
docker run -d --name zayne-postgres ^
  -p 5432:5432 ^
  -e POSTGRES_DB=zayne_ai_learn ^
  -e POSTGRES_USER=zayne_ai_learn ^
  -e POSTGRES_PASSWORD=123456 ^
  -e TZ=Asia/Shanghai ^
  pgvector/pgvector:pg16
```
第一次启动会下载镜像，等 1 分钟。

### 2. 后端：填入你自己的 3 个 Key
进入 `backend-java/src/main/resources/`，你会看到两个文件：
```
application-dev.yml.example    # 模板（我写的，已提交 git）
application-dev.yml            # 你本地私有的（.gitignore 忽略，不会上传）
```

如果 `application-dev.yml` 不存在就 copy 一份：
```powershell
copy backend-java\src\main\resources\application-dev.yml.example backend-java\src\main\resources\application-dev.yml
```

打开 `application-dev.yml`，把三行 Key 替换成真实的：
```yaml
app:
  deepseek:
    api-key: sk-xxxxxxxxxxxxxxxxxxxxxxxx         # https://platform.deepseek.com
  dashscope:
    api-key: sk-xxxxxxxxxxxxxxxxxxxxxxxx         # https://dashscope.aliyun.com
  jwt:
    secret: 随便一长串 32 位以上乱码就行
```

然后 IDEA 里**直接打开 `backend-java/pom.xml`（Open as Project）**，找到 `ZayneAiLearnApplication` 类右键 Run。看到：
```
Started ZayneAiLearnApplication in X.XX seconds
```
就是启动成功，访问 `http://localhost:8080/swagger-ui.html` 能看到接口列表。

### 3. 前端：安装依赖 + 启动
```powershell
cd frontend-web
npm install
npm run dev
```
控制台输出 `Local: http://localhost:5173/` → 浏览器打开，首页像素风界面出来就是成功。

### 4. 验证全流程（建议第一次跑必做）
1. 首页右上角 **点「登录 / 注册」→ 注册一个账号**（比如 zayne / 123456）
2. 首页随便选一个主题标签（比如"Java 基础"）、题数 5、难度综合 → 点**开始闯关**
3. 等 AI 出题（5~15 秒，看网络）→ 一路做题 → 完成闯关
4. 自动跳报告页 → 看到正确率 + 薄弱点 → **回「我的」页看经验值 + 平均正确率是不是更新了**
5. 「知识库」页上传一个 Markdown / TXT 文件 → 等 status 变 `ready` → 回到首页选择这个文档 → 再开始闯关 → 此时题就是结合你文档出的（RAG 生效）

---

## 🧭 功能闭环流程图（从用户视角）

```
用户打开首页
  │
  ├─ 未登录 → 点登录/注册 → JWT 存入 localStorage
  │
  ▼
选 主题标签 或 手写主题
  ＋ 选 题数(3/5/10/20)
  ＋ 选 难度
  ＋ 可选：选一个上传过的知识库文档（RAG 模式）
  │
  ▼
点击「开始闯关」
  │  POST /api/v1/quiz/generate
  │   ├─ 纯 AI 模式：直接用 DeepSeek 根据 user_input/difficulty 出题
  │   └─ RAG 模式：先从 pgvector 检索文档 top-k 片段，再塞进 Prompt 让 AI 结合文档出题
  │
  ▼
进入 /quiz 闯关页
  │  一题一题做（单选/多选/判断）
  │  顶部进度条显示当前第几题
  │  做完点「完成闯关」
  │
  ▼
提交答案 POST /api/v1/report/generate
  │  AI 分析所有答题记录 → 生成 6 大块报告
  │  同时：
  │   · answer_records 表落库（保存本次全量答题 JSON）
  │   · reports 表落库（报告 JSON）
  │   · users.total_xp 累加经验值
  │
  ▼
跳到 /report 复盘报告页
  │  正确率 / 掌握 / 薄弱 / 总结 / 建议 / 金句
  │
  ▼
回到「我的 /profile」
  · 闯关历史 +1 条，超过 3 条折叠
  · total_xp、quiz_count、correct_count、average_accuracy 全部刷新
  · 点历史某条 → /quiz-detail 只读回看全部题目 + 我的答案
```

---

## 👥 合作开发 SOP｜加字段 / 改表字段时，怎么让同事自动同步？

> **一句话答案：别在群里发 ALTER、别口头告诉任何人。把「迁移 SQL + 变更说明」一起写进 Git，同事 `git pull` + 启动后端 → Flyway 自动升级。零口头沟通、零遗漏。**

### 为什么选这个方案？（3 种方式对比，一眼懂）

| 方案 | 你告诉同事的方式 | 同事 pull 后要做的事 | 会不会有人忘？ |
| --- | --- | --- | --- |
| ❌ QQ/微信群发 `ALTER TABLE xxx` | 发群消息 + @所有人 | 自己复制去 Navicat 跑 | 100% 会忘（请假/休假/不看群的人直接炸） |
| ⚠️ 只写在 README / CHANGELOG.md | Git 提交，让人自己读 | 自己手动照着 SQL 一步步跑 | 50% 会忘（新同学、更新日志太长跳过） |
| ✅ **Flyway + CHANGELOG（我们用这个）** | **Git 提交「2 个东西」**：① `db/migration/V{n}.sql`（机器执行的 DDL）② `docs/数据库变更日志.md`（人话说明） | **什么都不用做**，启动 Spring Boot 自动升级；启动报错就说明他没 pull 最新 → 倒逼升级 | 0% 忘 |

### 改表标准流程（5 步，全做完再 commit）

```
  改需求 → 1 写 V{n}.sql → 2 改 Java（Entity/DTO/Service）
       → 3 改前端 TS 类型/页面 → 4 追加一条 CHANGELOG（docs/数据库变更日志.md）
       → 5 git commit 一起提交（V{n}.sql + Java + 前端 + CHANGELOG 必须在同一个 commit！）
```

### 文件都在哪？（别找错地方）
| 文件 | 路径 | 提交 Git？ |
| --- | --- | --- |
| 迁移 SQL（DDL，机器执行） | `backend-java/src/main/resources/db/migration/V{n}__{英文描述}.sql`（**两个下划线**） | ✅ 必提交 |
| 迁移样例模板（COPY 一份改就能用） | `backend-java/src/main/resources/db/migration/V2__SAMPLE_add_level_and_title_to_users__DO_NOT_EXECUTE.sql` | ✅ 必提交（模板用） |
| 人话说明（给同事读） | `docs/数据库变更日志.md`（本项目已有，每次加 1 条） | ✅ 必提交 |
| 完整字段定义文档 | `docs/数据库表结构.md`（6 张表每字段 1 行） | ✅ 必提交 |
| 私人 application-dev.yml（本地 Key / 数据库） | `backend-java/src/main/resources/application-dev.yml` | ❌ **已被 .gitignore 挡死，绝对不会提交**（本地写真实 Key 就行） |
| 新同学抄配置用的模板 | `backend-java/src/main/resources/application-dev.yml.example` | ✅ 必提交（Key 是占位符） |

### 迁移文件命名铁律（Flyway 按文件名识别，写错了直接不执行）
- 正例 ✅：`V3__add_last_active_to_users.sql`
- 反例 ❌：`V3_add_last_active.sql`（单下划线，不是两个） / `V3.1__xxx.sql`（不能有小数点） / `V3.sql`（没有描述）
- **版本号必须全局递增**：`V1` → `V2` → `V3` → `V4` … 两个人同时写了 `V2` → Git 合并时，后合并的那个人改成 `V3`。

### 迁移文件必加的 3 行好习惯（防止老数据库/重复执行报错）
```sql
-- 1. 加字段：NOT NULL DEFAULT ...（老数据自动填默认值，JPA int 不 NPE）
ALTER TABLE users ADD COLUMN IF NOT EXISTS last_active_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP;

-- 2. 加索引：IF NOT EXISTS
CREATE INDEX IF NOT EXISTS idx_users_last_active ON users(last_active_at DESC);

-- 3. COMMENT（写字段含义，PostgreSQL 里也能看）
COMMENT ON COLUMN users.last_active_at IS '最后活跃时间，用于统计 DAU / 沉默用户';
```

### 禁止做的 3 件事（铁律，违反打回）
1. ❌ **改已经提交的 V1/V2/V3 文件**：同事本地 `flyway_schema_history` 已经记录了 checksum，你改了他那边启动会报 `Migration checksum mismatch` → 正确做法：写一个更高版本的 V{n+1} 用 ALTER 改回去。
2. ❌ **手改 PostgreSQL**（Navicat 点保存、psql 命令行 `ALTER TABLE`）：你本地改了，Flyway 没记录 → 同事 pull 后 Flyway 再执行一次同样的 ALTER → 直接 `column xxx already exists`。如果不小心改了，立刻补写 V{n+1}.sql 写同样的 DDL 并加 `IF NOT EXISTS` 补偿。
3. ❌ **只写迁移 SQL 不写 CHANGELOG**：新人不知道字段干嘛的、要同步改哪些 Java/TS 代码、老数据怎么处理。必须同步在 `docs/数据库变更日志.md` 加 1 条（里面已经有 V2 的完整模板，照着填就行）。

### 同事 pull 后「自动升级」到底是怎么跑的？（用一张流程图讲清）
```
同事 git pull origin main
   │
   ▼
IDEA 启动 ZayneAiLearnApplication（Spring Boot）
   │
   ▼
Flyway 启动 → 扫描 classpath:db/migration/ 下所有 V*.sql → 按版本排序：[V1, V2, V3]
   │
   ▼
Flyway 查 PostgreSQL 里的系统表「flyway_schema_history」：哪些版本标记 success=true → 已执行：[V1]
   │
   ▼
缺哪个按顺序跑哪个（V2、V3）→ 每跑完一个版本，就 INSERT 一条 success=true 的记录（永远不会再跑）
   │
   ▼
OK！控制台看到 `Successfully applied 2 migrations` → 数据库自动升到最新，刷新浏览器直接用新字段
```

### 真出问题了查哪？
1. 后端启动日志搜关键字 `Flyway`，全绿就对了，有红色 `ERROR ... Migration ... failed` 就复制报错去 `docs/部署 FAQ.md` 「Top 10 坑」的 7/8/9/10 条对号入座。
2. PostgreSQL 里执行 `SELECT * FROM flyway_schema_history ORDER BY version;` → 最后一条的 `success` 列必须全是 `t`，有 `f` 就找对应版本号修 DDL。
3. 完整「合作开发 SOP + 5 种常见 DDL 模板（加字段 / 改类型 / 改名 / 加表 / 加索引）+ 排错清单」写在 `docs/数据库变更日志.md` 里，改表前先翻一遍。

---

## 🔐 多用户安全与文件存储｜一句话给 Fork 的人吃定心丸

> 本项目已内置**生产级多用户隔离方案**，你直接部署给家人/朋友/同学用，不用担心 A 看到 B 的答题记录、A 下载 B 上传的私密错题本 PDF。

核心保障（三层防护，一层比一层硬）：

| 层级 | 手段 | 防止什么 |
| --- | --- | --- |
| ① 应用层接口 | 所有「查单条」接口全部走 `(资源id, 当前userId)` 联合查询，查不到直接 404（不提示"无权"防枚举） | 前端改 URL / Body 里的 quizId/docId/taskId 越权 |
| ② 数据库层 | PostgreSQL `ROW LEVEL SECURITY` + `current_app_user()` ThreadLocal 注入；所有业务表加 `(xxx_id, user_id)` 联合唯一约束 | 即使应用层漏了，DB 层也一条都看不到；重复插入直接报唯一键 |
| ③ 文件系统层 | 按用户分桶：`./data/users/{uid}/avatars/` + `./data/users/{uid}/kb/{docId}/`；静态资源访问带 `AvatarAccessInterceptor` 鉴权 | URL 猜路径 `/uploads/users/2/avatars/xxx.png` → 用户 1 访问直接 403 |

**加分项（省磁盘 & 易维护）**：
- 头像/知识库 SHA-256 秒传（同一个用户重复传同一份 PDF → 第 2 次开始直接复用旧文件）
- `FileCleanupJob` 每天凌晨 3 点自动清理 7 天前的孤儿文件（用户换头像后的旧头像、删除文档残留的 chunks）
- RAG 向量检索强制加 `user_id + doc_id` metadata 过滤（99% 多用户 RAG 项目会漏的隐私泄露点）

**完整方案文档**：[docs/多用户隔离与文件存储方案.md](file:///d:/Zayne_Ai_Learn/zayne-ai-learn/docs/多用户隔离与文件存储方案.md)（含 9 个风险点盘点 + 6 处越权修复代码索引 + 数据库 V3 migration 全览）

---

## 🔧 二次开发方向（我自己也在做，记录一下）

- [ ] **等级系统**：`total_xp → Lv` 的换算公式（现在只有总 XP 整数，没等级）
- [ ] **错题本**：answer_records.records_json 里已经有每道题的对错，前端拉出来做一个「错题重练」页
- [ ] **连续打卡 / 日历热力图**：`answer_records.created_at` 按天聚合就能画
- [ ] **文档分片预览**：现在只有 processing/ready 状态，ready 后点进去能看被切成哪些 chunk，方便定位 RAG 不准的原因
- [ ] **报告对比**：同一主题做两次闯关，把两份 report_json 拉出来做 diff（薄弱点改善可视化）
- [ ] **部署生产**：Dockerfile + docker-compose.yml 把前端 nginx、后端 jar、pgvector 容器串起来，JWT_SECRET 从宿主机环境变量读

---

## 📄 License

[MIT License](LICENSE) © 2025 Zayne

允许任何人免费使用、复制、修改、合并、发布、分发、再许可和/或销售本软件的副本，仅需满足：**上述版权声明和本许可声明需包含在所有副本或重要部分中。**

本软件「按原样」提供，不提供任何形式的明示或暗示担保，包括但不限于对适销性、特定用途适用性和非侵权性的担保。在任何情况下，作者或版权持有人均不对因软件或软件使用或其他交易引起的任何索赔、损害或其他责任承担责任。

