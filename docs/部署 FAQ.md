# 部署 FAQ & 常见坑排查（按当前代码真实架构，不瞎编）

> 只收录真的会碰到的 10 个问题。如果你碰的问题这里没有，按最后一节「排错万能思路」自己查 80% 都能定位。

---

## 🐛 Top 10 常见问题

### 1. 启动后端报：`ERROR: type "vector" does not exist` 或 `function vector_show() does not exist`
**原因**：你用的 PostgreSQL 镜像没有 pgvector 扩展。常见两种情况：
- 你用的是纯 `postgres:16` 镜像（官方镜像不带 vector 类型）
- 你在本机装了 PostgreSQL 16，但 `CREATE EXTENSION vector;` 报找不到文件（因为没装 pgvector 二进制扩展包）

**解决（永远推荐第一个）**：
```powershell
# 删你现在的坏容器
docker rm -f zayne-postgres
docker volume rm zayne-pgdata   # 可选，如果你之前有坏数据就删

# 重新用官方 pgvector 镜像启动（一行，本地运行指南里那行）
docker run -d --name zayne-postgres --restart unless-stopped ^
  -p 5432:5432 ^
  -e POSTGRES_DB=zayne_ai_learn ^
  -e POSTGRES_USER=zayne_ai_learn ^
  -e POSTGRES_PASSWORD=123456 ^
  -e TZ=Asia/Shanghai ^
  -v zayne-pgdata:/var/lib/postgresql/data ^
  pgvector/pgvector:pg16
```
它自带 `vector` 扩展，`schema.sql` 里那句 `CREATE EXTENSION IF NOT EXISTS vector;` 会一次性成功。

---

### 2. 启动后端报：`FATAL: password authentication failed for user "zayne_ai_learn"`
**原因 4 选一**（按概率排序）：
1. 你没起数据库容器 → `docker ps` 看不到 zayne-postgres：→ `docker start zayne-postgres`
2. 你起了一个 zayne-postgres 容器，但创建时环境变量 `POSTGRES_PASSWORD` 不是 `123456`（比如第一次跑时写了别的，Docker Volume 把旧密码保留下来了）→ 见方式 B 删容器+删 volume 重建
3. 你本机安装了 PostgreSQL（不用 Docker），它已经占用了 5432 端口，后端连到了你本机的 PG 而不是 Docker 里的 → `netstat -ano | findstr 5432`，看看 LISTENING 的 PID 是啥；如果是你本机的 postgres.exe，就把 Docker 容器映射到别的端口（比如 `-p 5433:5432`），然后在 application-dev.yml 里把 URL 端口也改成 5433
4. 你手动改了 `application-dev.yml` 的 password 但和 Docker 容器实际密码对不上

**定位神器命令**：
```powershell
# 看容器输出（如果数据库启动失败会在这里说原因）
docker logs -f zayne-postgres --tail 50
```

---

### 3. 点「开始闯关」后 Toast 提示：「API Key 无效 / 鉴权失败 401」或「DEEPSEEK_API_KEY is empty」
**原因**：application-dev.yml 里 3 个 Key 没填 / 填错 / 文件没生效。

**逐行对照自查**：
1. 文件是不是在这里？→ `zayne-ai-learn\backend-java\src\main\resources\application-dev.yml`
   - ❌ 不是 application.yml（application.yml 是公共配置，Key 全是空默认值，故意的！）
   - ❌ 不是 backend-java 根目录
   - ❌ 不是项目根 zayne-ai-learn 根目录
2. 内容是不是 2 空格 YAML 缩进（YAML 对缩进极敏感，用 Tab 会直接报错）：
   ```yaml
   app:
     deepseek:
       api-key: sk-xxxx      # ← 注意这一行前面是 4 空格（app 0，deepseek 2，api-key 4）
     dashscope:
       api-key: sk-xxxx      # ← 4 空格。如果你这里写成 2 空格，Spring Boot 会读不到
   ```
3. **JWT 密钥改了会让老 JWT 失效**：如果你之前已经登录过、填完 3 个 Key 重启后端 → 前端**必须手动登出重登一次**（不然老 token 被新 JWT_SECRET 验不过，全接口 401）。

---

### 4. 页面出现「平均正确率 24.333333333333332%」或者 2 个小数点
**理论上不会出现了**（因为我们改了 2 处兜底）：
- 后端：SUM(correct)/SUM(total)×100 → Math.round 取整
- 前端 `Profile.vue`：`Math.round(userInfo.average_accuracy ?? 0)`

如果还出现，那是**老数据 answer_records 里 accuracy 字段被历史代码写成了超长小数**，或者你用了旧的 AVG 口径。
- **解决**：重新做一次闯关刷新最新统计（新的走新口径）；或者直接去数据库查一下新写的 SQL 是不是对的：
  ```sql
  SELECT user_id, SUM(total_questions) t, SUM(correct_count) c,
         ROUND(SUM(correct_count)*100.0 / NULLIF(SUM(total_questions),0),0) avg
  FROM answer_records GROUP BY user_id;
  ```
  如果这一句查出来就是整数，后端没问题；否则就是前端取数据时字段名写错（比如把 total_accuracy 当成了 average_accuracy）。

---

### 5. 选了「正确」被判错，但正确答案也显示 A（判断题视觉矛盾）
**理论上也修好了**——见「技术方案设计.md 4.2 节」：判断题 options.key 全是 A/B，没有任何 T/F。

如果你还碰到这个幻觉，**打开 Chrome DevTools → Network，找到当时 POST /report/generate 的请求体**，看一眼：
```json
{
  "quiz_id": "...",
  "answers": [
    {"question_id": "q5", "selected": ["T"]}   // ← 这里如果是 T/F，说明某个老分支的 QuestionCard.vue 没更新
  ]
}
```
正确的应该是 `"selected": ["A"]` 或 `["B"]`。如果是 T/F，那就是你本地还在跑旧代码（Vite 热更新缓存），解决：
```powershell
cd frontend-web
rm -r node_modules/.vite    # 清 Vite 缓存
npm run dev
```
硬刷新页面（Ctrl+Shift+R）就行。

---

### 6. 知识库上传一直显示 `processing`，1 分钟都不变 `ready`
**3 个常见原因**：
1. **百炼 DashScope Key 没填 / 填错** → 后端异步线程打 ERROR 日志：`DashScope API 401 Authentication failed`。打开 IDEA Console 按关键词 `chunk_count` / `DashScope` / `401` 搜。
2. **文档格式不支持** → 比如上传了 `.doc` 老格式（只支持 `.docx`，`.doc` 需要装 LibreOffice，当前代码没集成），或者 PDF 是加密 / 纯扫描件无文字层。
3. **第一次上传文档时 LangChain4j 建向量表失败**（如果你用的是纯 PostgreSQL 而不是 pgvector 镜像）→ 看后端 Console 里 `CREATE TABLE langchain4j_embedding_store` 有没有报错。

**定位万能方法**：
```sql
-- 直接查 kb_documents 表的 error_message 字段（processing 时一般是空，failed 才会有，但 1 分钟还 processing 可能是线程挂了，error_message 就没写）
SELECT doc_id, status, chunk_count, error_message FROM kb_documents ORDER BY created_at DESC LIMIT 3;
```
**如果 error_message 也是空且一直 processing**，说明异步线程死了（异常没 catch），直接去 IDEA 后端 Console 翻最近 50 行 ERROR 堆栈。

---

### 7. 上传头像后不显示（`<img>` 显示破图），但本地文件夹里确实有图片
**100% 是 WebMvcConfig 的静态资源映射没生效**。

**两件事确认**：
1. `config/WebMvcConfig` 里有没有这一段（必须有）：
   ```java
   @Override
   public void addResourceHandlers(ResourceHandlerRegistry registry) {
       String uploadDir = Paths.get(knowledgeUploadDir, "avatars").toAbsolutePath().toUri().toString();
       registry.addResourceHandler("/uploads/avatars/**")
               .addResourceLocations(uploadDir);
   }
   ```
   其中 `knowledgeUploadDir` 默认是 `./data/uploads`（绝对路径展开后是 `D:\Zayne_Ai_Learn\zayne-ai-learn\data\uploads` + `/uploads/**` 虚拟路径）。
2. 你是不是把后端运行在了**其它工作目录**？比如 IDEA Run Configuration 的 Working directory 写成了 `D:\Zayne_Ai_Learn` 而不是 `D:\Zayne_Ai_Learn\zayne-ai-learn\backend-java`？相对路径 `./data/uploads` 会从 Working directory 开始解析，写错就会找错位置。
   - 改法：IDEA → Run/Debug Configuration → 找到 ZayneAiLearnApplication → Working directory → 写 `$MODULE_WORKING_DIR$` 或手动填 backend-java 目录绝对路径。

---

### 8. 改完昵称 / 头像，页面没刷新，要手动刷新浏览器才变
**理论上已修**（PUT /profile 返回完整 UserProfile，前端 `userStore.updateProfile` 优先用响应同步）。

如果还没刷新，**打开 Chrome DevTools → Network，看 PUT /api/v1/user/profile 接口的响应体是不是完整的 UserProfile**：
```json
{
  "code": 0,
  "data": {
    "id": 1,
    "nickname": "新昵称",
    "avatar_url": "/uploads/avatars/new.png",
    "total_xp": 2480,
    "quiz_count": 17,
    "correct_count": 82,
    "average_accuracy": 76
  }
}
```
- ❌ 如果响应 `data` 是 `true`、`{} 空对象`、或者只返回 `{nickname: "新昵称"}` 这种部分字段——**说明你跑的不是最新后端代码**（旧版 PUT 返回的是 ApiResponse<Void>）。后端热部署没生效，IDEA 里手动点 Build → Rebuild Project 再重启。
- ✅ 如果响应里有完整 UserProfile，但前端 Pinia 的 userStore.userInfo 没更新——就是 `stores/user.ts` 里的 `if (profile && profile.id)` 判定没命中（因为 JSON 下划线字段被你手动改成驼峰了，导致 profile.id 读不到）。这个概率低，用 Vue DevTools 直接看 userStore 结构就能秒定位。

---

### 9. 前端 npm run dev 启动后首页「知识库文档」下拉是空的，但是我知识库页明明上传过 2 个 ready 的文档
**原因**（已修过一次）：
1. 登录状态变化时没重载 `docColumns` → Index.vue 里有 `watch(() => userStore.isLogin, loadDocuments, { immediate: true })`，现在有；如果没了就是你改代码删了。
2. Picker 的 columns 格式写错了（Vant 要求是 `[{text: "显示名", value: "doc_id"}]` 数组，不能写成 `{values: [...]}` 老语法）。打开 Index.vue 里：
   ```ts
   const docColumns = computed(() => [
     docs.value.map(d => ({ text: d.fileName, value: d.docId }))
   ])
   ```
   就这种写法，最稳。
3. 打开首页的 Network 面板，看看 `GET /api/v1/knowledge/documents` 有没有发出：
   - 没发出 → 登录状态 isLogin=false 或 watch 没触发（你手动刷新一下页面触发 immediate）
   - 发出了但返回数组是空 → 后端数据表里的 user_id 不对（这 2 个文档属于另一个用户？），直接去数据库查：
     ```sql
     SELECT doc_id, user_id, file_name, status FROM kb_documents;
     SELECT id, username FROM users WHERE username = '你当前登录的账号';
     -- 对比 user_id 和 id 对不对得上
     ```

---

### 10. git push 被拒绝：`failed to push some refs to https://github.com/ZayneM80/AI_Learn.git` 或 `main -> main (fetch first)`
**原因**：远端 GitHub 仓库不是空的（你创建时勾选了 Initialize with README 或之前推过别的内容），你本地又是 `git init` 的全新历史，两边历史完全不相交，Git 不敢自动合。

**两种方法（选一个）**：

**方法 A：强推覆盖（最快，推荐私用仓库）**
```powershell
cd d:\Zayne_Ai_Learn\zayne-ai-learn
git push --force -u origin main
```
⚠️ 远端仓库的现有内容（不管是啥）会被**完全覆盖**成我们本地的 110 文件 1 次 commit。私用仓库没问题，多人协作仓库慎用。

**方法 B：先把远端仓库删空重建**（适合 method A 还是被 GitHub 权限拒绝的情况）
1. 到 GitHub → ZayneM80/AI_Learn → Settings → 滑到底 → **Delete this repository**
2. 重新 **Create a new repository** → 名字还叫 `AI_Learn`，**别勾任何** Initialize with README / Add .gitignore / Choose a license → Create Repository
3. 回到本地 PowerShell 执行：
   ```powershell
   git push -u origin main
   ```
   这次仓库完全空的，100% 成功。

---

## 🧭 排错万能思路（碰到新问题先按这个来）

不管什么问题（出题失败、报告空白、上传报错、UI 显示错……），**永远按这个顺序查 3 个地方，80% 的问题 3 分钟内自己定位到**：

1. **前端 Network 面板（Chrome DevTools F12 → Network）**
   - 找到你点按钮后触发的那条 API 请求（比如出题就是 /quiz/generate，上传文档就是 /knowledge/documents POST）
   - 看 **Status Code** 是 2xx / 4xx / 5xx：4xx = 前端参数错（没传 token、字段错、校验没过）；5xx = 后端崩了（下一步看后端日志）
   - 看 **Request Payload**（传给后端啥参数）和 **Response**（后端返回了啥）。**80% 的问题看一眼 Response 的 message 就懂**（比如「文档大小超过 10MB」「题数不能为 0」「JWT expired」）。

2. **IDEA 后端 Console（Spring Boot 默认彩色日志）**
   - 只看 ERROR 行和 WARN 行（INFO 可以忽略）。ERROR 行下面紧跟着 30 行堆栈，**堆栈最上面第一行「Caused by:」就是根因**（比如 `InvalidApiKeyException: Invalid API key`、`NullPointerException: knowledgeUploadDir is null`）。
   - 找关键词：`com.zayne.ailearn` → 这是我们自己代码的包名，堆栈里第一个出现 `com.zayne.ailearn.service.XxxService.methodName(Line:xx)` 就是出错的代码位置 + 行号，点一下直接跳过去。

3. **数据库直接查**（IDEA Database 工具 / DBeaver / psql）
   - UI 上显示"空列表/没数据/统计错"——90% 都是数据库里数据就是这个样子，不是代码 bug。直接 SELECT 一下看看数据对不对，别对着前端瞎猜。
   - 常用查询（复制粘贴就能查）：
     ```sql
     -- 我是谁？当前 token 对应用户 id=?
     SELECT id, username, nickname, total_xp FROM users;

     -- 最近 5 次闯关
     SELECT ar.quiz_id, ar.total_questions, ar.correct_count, ar.accuracy, ar.created_at
       FROM answer_records ar
      WHERE user_id = 1
      ORDER BY created_at DESC LIMIT 5;

     -- 知识库文档状态一览
     SELECT doc_id, status, chunk_count, error_message, created_at FROM kb_documents ORDER BY 5 DESC;
     ```

---

## 💰 个人开发月成本参考（你自己用，花不了多少）

列出来防止你被莫名其妙扣费：
| 项目 | 成本 | 备注 |
| --- | --- | --- |
| **DeepSeek 出题+报告** | 每月 5~30 元 | 100 万 token ≈ 1 元；一天做 3 次 10 题闯关 ≈ 花 0.3 元。学生认证有免费额度送。|
| **百炼 RAG Embedding** | 每月 0~5 元 | text-embedding-v4 新用户免费额度 100 万 token 每月，个人用够了；超出 1 元 ≈ 100 万 token。文生图 wanx-v1 每张 0.08 元（当前代码默认关闭文生图，只开 Embedding）。|
| **Docker Desktop + pgvector** | 0 元 | 全部本机。 |
| **服务器部署（可选）** | 每月 30~80 元 | 阿里云轻量 2C2G 就行（Docker 跑 jar + nginx + postgres/pgvector）。 |
| 合计 | 每月 10~30 元 就能玩得很爽 | 大模型两家都是按用量，不用不花钱。 |

如果某月月结突然暴涨，立刻去两家控制台查 token 用量明细（DeepSeek 后台 / 百炼 dashscope 控制台）。常见两个坑：
- 某个 async 出题任务死循环重试 → 一夜刷了 100 万 token：加个任务失败最多重试 2 次的逻辑
- RAG 知识库一次性上传 10 本小说 → 分块 10 万个向量化 → 百炼直接扣款 30 元：先传 1 篇短文档试一下，没问题再批量
