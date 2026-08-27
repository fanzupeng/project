# 智能健康咨询平台 · 会话上下文档案

> 用途：跨终端/跨会话续接。下次启动 Claude Code 时，**先读本文件**即可恢复全部上下文，
> 无需重读历史对话。阅读本文件后若信息与代码不一致，以代码为准并更新本文件。
> 最后更新：2026-08-27

---

## 1. 一句话概述

Spring Boot 3.3 + Vue3 前后端分离的「智能前置问诊」平台，位于 `D:\智能健康咨询平台`。
已迭代 7 步：工程骨架 → v2 数据模型 → REST 接口 → 大模型统一服务层 → WebSocket 实时问诊 → Redis 缓存与限流 → **前端聊天式交互**（沉浸首页+两栏对话+历史记录，流式打字机+Markdown）。
后端 16 个冒烟测试全绿（H2 内存库，不依赖 MySQL/Redis）；真机联调全通（MySQL root/123456 + Redis 3.0.504 + DeepSeek key）。

---

## 2. 环境状态（2026-08-27 实测真值）

| 项 | 状态 | 说明 |
| --- | --- | --- |
| JDK / Maven / Node | ✅ | 21 / 3.9.16 / 22.19 |
| MySQL 8.0 | ✅ **3306 已监听，root/123456 联通** | `application-dev.yml` 已改默认密码 `123456`；⚠️ JDBC URL 必须用 `characterEncoding=UTF-8`（`utf8mb4` 会抛 UnsupportedEncodingException） |
| Redis | ✅ **6379 已监听**（winget 装 `Redis.Redis` 3.0.504，Windows 服务 `Redis` 自动启动） | 安装于 `C:\Program Files\Redis`，`redis-cli.exe` 可直接调用 |
| 测试策略（无 Redis 也能跑） | ✅ | `spring.cache.type=simple`（内存缓存）+ `@MockBean StringRedisTemplate` |
| 大模型 API key | ✅ **DeepSeek 已配置** | `LLM_DEEPSEEK_API_KEY` 已 setx 持久化（用户级环境变量），真实调用验证通过（REST 对话 / 异步报告 / WS 流式） |

**续接优先事项**：① ✅ MySQL（root/123456）；② ✅ Redis（winget `Redis.Redis` 3.0.504）；③ ✅ LLM 已配 DeepSeek key 并真机验证（对话/报告/WS 流式）；④ 可选：切智谱 GLM 或新增功能。

---

## 3. 技术栈与关键版本

- 后端：Spring Boot 3.3.4、MyBatis-Plus 3.5.9、MySQL 8.0、Redis、WebSocket、WebClient(SSE)、JWT 0.12.5、BCrypt(仅 spring-security-crypto)、Hutool、H2(test)、**spring-boot-starter-aop**（限流切面）
- 前端：Vue 3.5、Vite 6、Element Plus 2.9、Pinia、Vue Router 4、axios
- 端口：后端 8080、前端 5173（Vite 代理 `/api` 与 `/ws` 到后端）

---

## 4. 工程结构（后端包 `com.health.consultation`）

```
backend/
├─ pom.xml                          # 注意 mybatis-plus-jsqlparser（分页插件独立模块）
├─ sql/init.sql                     # v2 建库建表（7 张表）
├─ sql/upgrade_v2.sql               # v1→v2 迁移（含历史数据迁移）
└─ src/main/
   ├─ java/…/
   │  ├─ HealthConsultationApplication.java  # @SpringBootApplication @MapperScan @EnableScheduling
   │  ├─ config/    # MybatisPlusConfig / RedisConfig(@EnableCaching+条件化CacheManager) /
   │  │             # WebSocketConfig / WebMvcConfig(CORS+JWT白名单) / AsyncConfig(@EnableAsync) /
   │  │             # PasswordConfig / DataInitializer(种子: admin/guest/12科室/25症状/问卷5题)
   │  ├─ common/
   │  │  ├─ Result.java / ResultCode.java(含429 RATE_LIMITED)
   │  │  ├─ annotation/RateLimit.java
   │  │  ├─ aspect/RateLimitAspect.java        # Redis Lua 固定窗口限流
   │  │  ├─ constant/RedisConstants.java
   │  │  ├─ redis/RedisCacheUtil.java          # JSON 读写 + 限流(fail-open)
   │  │  ├─ exception/ (GlobalExceptionHandler/BusinessException)
   │  │  ├─ interceptor/JwtInterceptor.java    # 校验 JWT，写 request attribute loginUserId
   │  │  ├─ filter/AccessLogFilter.java        # 接口访问日志（方法/路径/用户/状态/耗时）
   │  │  └─ utils/ (JwtUtils / UserContext)
   │  ├─ controller/  # Auth(register/login/guest/me) / Questionnaire(current/submit) /
   │  │               # Consultation(session/list/{id}/regenerate/finish) / Chat(send/history) /
   │  │               # Dict(departments/symptoms，公共只读) / Llm(stats)
   │  ├─ domain/
   │  │  ├─ entity/   # User / ConsultationSession / ConsultationMessage / DepartmentDict /
   │  │  │            # SymptomDict / QuestionnaireTemplate / QuestionnaireQuestion
   │  │  ├─ dto/  vo/ enums( SessionStatus 1进行中2结束3取消 / ReportStatus 0未生成1生成中2完成3失败 / MessageRole USER|AI )
   │  ├─ llm/         # ★统一大模型层
   │  │  ├─ LlmService.java(接口) / DeepSeekServiceImpl / GlmServiceImpl / LlmProvider
   │  │  ├─ LlmGateway.java           # 门面：配置选型+失败降级+统计+场景方法(predictSymptoms/recommendDept)
   │  │  ├─ LlmPrompts.java           # 4 场景提示词（实时问诊/症状预判/科室推荐/问诊报告）
│  │  │                            # ★实时问诊人设=全科前置问诊医生（提取关键信息/信息不足引导/输出
│  │  │                            #  【症状分析】【推荐科室】【温馨提示】，禁处方/确诊/具体药品）
   │  │  ├─ config/LlmProperties.java # 绑定 llm.* yml
   │  │  ├─ support/ (AbstractOpenAIService: RestClient同步+WebClient SSE+超时 / LlmUsageStats)
   │  │  └─ model/ (ChatMessage / LlmChatRequest / LlmChatResponse / LlmStatsVO)
   │  ├─ mapper/      # 7 Mapper + resources/mapper/ConsultationSessionMapper.xml(分页)
   │  ├─ service/     # Auth/Questionnaire/Consultation/Chat + Session/Message/Dict(IService CRUD)
   │  │               # + DictCacheService(缓存访问层，规避自调用穿透)
   │  └─ websocket/   # AuthHandshakeInterceptor(握手鉴权+绑定会话) / ChatWebSocketHandler(流式) /
   │                  # ChatSessionManager(userId→sessionId→连接 + Redis hash 连接信息) /
   │                  # HeartbeatTask(心跳扫描) / WsFrame(统一JSON帧)
   └─ resources/ application.yml / -dev / -prod / mapper/
frontend/
├─ package.json       # 新增 markdown-it / highlight.js / dompurify
├─ vite.config.js     # 别名@ + /api、/ws 代理 + manualChunks 分包
├─ .env.development / .env.production   # VITE_API_BASE / VITE_WS_URL
└─ src/
   ├─ api/ (auth/consultation/chat/dict)          # dict 新增（症状/科室字典）
   ├─ components/
   │  ├─ chat/    # SessionList(左会话列表) / MessageBubble(气泡+打字机+Markdown) / ChatInput(输入区，IME 防误发)
   │  └─ report/ReportDetail.vue  # 报告详情三态+留痕（ReportView 与历史记录抽屉共用）
   ├─ stores/ user.js / chat.js   # ★chat.js：会话/消息/WS 状态机（单例连接，切换=断旧连新）
   ├─ utils/ request.js / token.js / ws.js(心跳+指数退避重连+帧解析) /
   │         markdown.js(markdown-it+DOMPurify+hljs) / format.js / session.js
   ├─ styles/index.scss           # + .markdown-body / .cursor 光标 / 滚动条
   └─ views/ Login / Home(沉浸式首页+症状 chips→/chat?symptom=) /
              Chat(两栏：左会话列表+右聊天窗，移动端抽屉；流式打字+Markdown) /
              Questionnaire(动态表单) / ReportList(卡片+详情抽屉+继续对话) / Report(包 ReportDetail)
```

---

## 5. 数据模型（v2 核心，7 表）

| 表 | 关键字段 | 说明 |
| --- | --- | --- |
| sys_user | username/password/**real_name/gender/birth_date**/phone/role/status | 唯一 uk_username |
| consultation_session | **session_code**(唯一)/user_id/**template_id**(可空)/symptom_desc/answers_json/start_time/end_time/**final_dept_id**/dept_name/risk_level/summary/**report_status**/**status** | 一条会话承载问卷报告或在线咨询 |
| consultation_message | session_id/**role**(USER/AI)/content/**token_count**/msg_time | 对话全量入库留痕 |
| department_dict | dept_code/dept_name/dept_desc/**symptom_range** | 12 科室种子 |
| symptom_dict | symptom_code/symptom_name/**common_causes**/**dept_id**/keyword | 25 症状种子，支持关键词计分导诊 |
| qa_template / qa_question | — | 问卷采集（v1 保留） |

全部表含 `deleted` 逻辑删除列（MP 全局配置）。

---

## 6. 六步迭代交付与关键决策

1. **工程骨架**：分层 controller/service/mapper/domain/config；DeepSeek/智谱统一接入层预留。
   - 坑：MyBatis-Plus 3.5.9 分页插件拆到独立模块 → pom 加 `mybatis-plus-jsqlparser`。
2. **v2 数据模型**：以「会话+消息+字典」为核心重写持久层（废弃 consultation_record/Redis 历史）。
   - 消息**入库**留痕（医疗规范）；`matchDept` 症状字典关键词计分导诊。
3. **REST 接口**：统一 Result/ResultCode/全局异常/校验/CORS；新增**游客登录**(`POST /api/auth/guest`)、
   **AccessLogFilter** 访问日志、字典开放公共只读。
4. **大模型统一层**：`LlmService`+`DeepSeekServiceImpl`/`GlmServiceImpl`+`LlmGateway`；
   超时(`llm.timeout-seconds`)/失败降级(`llm.fallback-enabled`)/统计(`GET /api/llm/stats`)；
   `LlmPrompts` 4 场景模板。旧类名 `LLMService/LLMProvider/LLMPrompt/LLMChat*` 已全部改名。
5. **WebSocket**：握手拦截器校验 token+会话归属；`WsFrame{type,content,sessionId,timestamp}`；
   心跳 ping/pong + HeartbeatTask 超时断开(60s)；`ChatSessionManager` 多会话隔离；
   前端 `utils/ws.js`（心跳/指数退避重连/帧解析）。
6. **Redis 缓存与限流**：`DictCacheService`(字典 24h) + 会话 getById/updateById 缓存+写失效(10min)；
   `@RateLimit`+`RateLimitAspect`(Lua 固定窗口，429)；`RedisCacheUtil`；WS 连接信息写 Redis hash。

---

## 7. 配置与切换

- `application.yml`（公共）：`spring.cache.type: redis`、`llm.*`、`jwt.*`、`websocket.*`、`cors.*`
- `application-dev.yml`：MySQL(`root/root` 待改)/Redis 连接、debug 日志
- `application-prod.yml`：环境变量注入、关闭 SQL 日志、收紧 CORS
- 环境变量：`JWT_SECRET` `LLM_PROVIDER` `LLM_DEEPSEEK_API_KEY` `LLM_ZHIPU_API_KEY` `LLM_FALLBACK_ENABLED` `MYSQL_USER/PASSWORD` `REDIS_*` 等
- 测试 `src/test/resources/application.yml`：H2 + `spring.cache.type=simple`（勿改回 redis）

---

## 8. 验证方式

```bash
cd backend && mvn clean test      # 16 用例全绿（必须 clean，防 target 残留旧 XML）
cd frontend && npm run build      # Vite 构建
# 真实联调（需 MySQL 密码修正 + Redis 启动）：
cd backend && mvn spring-boot:run
```
冒烟测试 `ApplicationSmokeTest` 覆盖：上下文装配/LLM 默认路由/种子数据(12科室25症状)/admin+guest 登录/
会话创建+分页 XML/消息持久化/字典匹配(咳嗽→呼吸内科, 腰背痛→骨科)/报告归属/LLM 统计/提示词场景/
WS 会话隔离+帧序列化/缓存读取+会话缓存失效/限流 fail-open。

---

## 9. 账号与密钥

- 管理员：`admin / 123456`（DataInitializer 种子，首次启动自动创建）
- 游客：`guest`（免密登录接口发令牌）
- 数据库：`root / 123456`（`application-dev.yml` 已配置；本机 MySQL 8.0.40 实测连通）
- LLM key：DeepSeek 已配置（`LLM_DEEPSEEK_API_KEY` 已 setx 持久化到用户环境变量）；`llm.provider: deepseek` 为默认；切智谱需设 `LLM_ZHIPU_API_KEY` + `llm.provider: zhipu`

---

## 10. 已知问题 / 未验证项 / 下一步

- [x] MySQL root 密码 → 已确认 `root/123456` 并更新 `application-dev.yml`（真机联调通过）
- [x] Redis → 已 winget 安装 `Redis.Redis` 3.0.504，Windows 服务自动启动，缓存写入/限流/序列化真机验证通过
- [x] LLM 真实调用 → 已配 DeepSeek key（`LLM_DEEPSEEK_API_KEY` setx 持久化），验证：REST 对话 2.4s 回复、异步报告生成（风险/科室/摘要）、WS 流式（ready→120+chunk→done）、消息入库、统计成功率 100%
- [ ] 可选：切换智谱 GLM（配 `LLM_ZHIPU_API_KEY` 即可）；新增功能见下方"潜在下一步"
- [ ] 潜在下一步：字典管理后台 CRUD（自动走缓存失效）、令牌桶限流变体、OpenAPI/Swagger 文档、
      消息表分页读取、Redis 会话存储多实例广播（当前为单实例内存路由 + Redis 记录信息）

---

## 11. 坑与约定（重要）

- MP 3.5.9：分页插件需 `mybatis-plus-jsqlparser`；`PaginationInnerInterceptor` 在 `extension.plugins.inner`
- 每次构建用 `mvn clean`（`target/classes` 残留已删 XML 会报 "Failed to parse mapping resource"）
- 命名：统一 `Llm*`，勿再引入 `LLMService/LLMProvider/LLMPrompt/LLMChat*` 旧名
- 限流切面需要 `spring-boot-starter-aop`
- 字典缓存走 `DictCacheService`（业务类内自调用会绕过 Spring Cache 代理）
- `RedisCacheManager` 是条件 Bean（`spring.cache.type=redis` 才创建），测试用 simple
- 注解启用位置：`@EnableScheduling`(启动类) / `@EnableCaching`(RedisConfig) / `@EnableAsync`(AsyncConfig)
- H2 测试 schema 必须镜像 `init.sql`（`src/test/resources/schema.sql`）
- Redis 不可用策略：缓存读兜底 DB、限流 fail-open（有意为之）
- 会话状态变更必须走 `ConsultationSessionService.updateById`（带缓存失效），勿直接 mapper 改
- **⚠️ Windows 中文路径坑**：`D:\智能健康咨询平台` 下 `mvn spring-boot:run` 会因 fork 子进程 classpath 中文乱码报 `ClassNotFoundException: HealthConsultationApplication`。启动后端改用：`mvn package -DskipTests` + `java -jar target/health-consultation.jar`
- **⚠️ JDBC URL**：`characterEncoding=utf8mb4` 在 Connector/J 8 抛 `UnsupportedEncodingException`，必须用 `characterEncoding=UTF-8`（库/表仍为 utf8mb4 不受影响）
- **限流 429 的真实形态**：`GlobalExceptionHandler.handleBusiness` 统一返回 **HTTP 200 + body.code=429**（前端 `request.js` 按 body code 判断，行为正确）；CONTEXT 旧文"超限返回 HTTP 429"指 body 码而非 HTTP 状态
- 后端日志中文乱码是 MyBatis `StdOutImpl` 用 GBK 打印 System.out 所致，**数据入库不受影响**（JDBC UTF-8 参数绑定），控制台乱码可忽略
- **⚠️ WS UserContext bug（2026-08-27 真机发现并已修复）**：WS 请求不经 `JwtInterceptor`，`AuthHandshakeInterceptor` 仅把 userId 放入 session 属性、未设 `UserContext`（ThreadLocal）→ `ChatServiceImpl` 归属校验在 WS 线程取到 null，报"会话不存在"、无法流式对话。修复：`ChatWebSocketHandler.handleTextMessage` 用握手绑定的 userId 补设 `UserContext`（try-finally 清理）。REST 不受影响（`JwtInterceptor` 设置）。
- `mvn clean test` 会删除 `target/` 下的 jar，测试后用 `mvn package -DskipTests` 重新生成再 `java -jar` 启动
- 后端运行中 `mvn package` 会因 jar 被进程占用报 `Unable to rename ...jar.original`，先停后端进程再打包
