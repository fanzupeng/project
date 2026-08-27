# 智能健康咨询平台 · 前置问诊项目

基于 **Spring Boot 3.x + Vue3** 的前后端分离工程骨架，面向「前置问诊」场景：
用户填写标准化问卷 → AI（DeepSeek / 智谱 GLM 可切换）生成结构化问诊报告，并支持 WebSocket 实时 AI 对话追问。

## 技术栈

| 端 | 技术 |
| --- | --- |
| 后端 | Spring Boot 3.3 · MyBatis-Plus · MySQL 8.0 · Redis · WebSocket · WebClient(SSE 流式) · JWT |
| 前端 | Vue 3 · Vite 6 · Pinia · Vue Router 4 · Element Plus · axios |
| 大模型 | DeepSeek / 智谱 GLM 统一接入层（OpenAI 兼容协议，`llm.provider` 一键切换） |

## 工程目录树

```
D:\智能健康咨询平台
├── README.md
├── backend/                                  # 后端工程（Maven）
│   ├── pom.xml
│   ├── sql/
│   │   ├── init.sql                          # 建库建表脚本（v2 模型）
│   │   └── upgrade_v2.sql                    # v1→v2 迁移脚本
│   └── src/main/
│       ├── java/com/health/consultation/
│       │   ├── HealthConsultationApplication.java
│       │   ├── config/                       # 全局配置类
│       │   │   ├── MybatisPlusConfig.java    # 分页插件
│       │   │   ├── RedisConfig.java          # Redis 序列化
│       │   │   ├── WebSocketConfig.java      # /ws/chat 注册
│       │   │   ├── WebMvcConfig.java         # CORS + JWT 拦截器
│       │   │   ├── AsyncConfig.java          # 大模型异步线程池
│       │   │   ├── PasswordConfig.java       # BCrypt
│       │   │   └── DataInitializer.java      # 种子数据（admin/问卷/科室与症状字典）
│       │   ├── common/                       # 通用层
│       │   │   ├── Result.java               # 统一响应体
│       │   │   ├── ResultCode.java
│       │   │   ├── annotation/RateLimit.java # 限流注解
│       │   │   ├── aspect/RateLimitAspect.java # 限流切面（Redis Lua）
│       │   │   ├── constant/RedisConstants.java
│       │   │   ├── redis/RedisCacheUtil.java # 缓存工具类（JSON/限流）
│       │   │   ├── exception/                # 全局异常处理
│       │   │   ├── interceptor/JwtInterceptor.java
│       │   │   └── utils/                    # JwtUtils / UserContext
│       │   ├── controller/                   # 控制层
│       │   │   ├── AuthController.java
│       │   │   ├── QuestionnaireController.java
│       │   │   ├── ConsultationController.java
│       │   │   ├── ChatController.java
│       │   │   ├── DictController.java       # 科室/症状字典
│       │   │   └── LlmController.java        # 大模型调用统计
│       │   ├── domain/                       # 领域层
│       │   │   ├── entity/                   # User / 问诊会话 / 问诊消息 / 科室与症状字典 / Questionnaire*
│       │   │   ├── dto/                      # 请求 DTO
│       │   │   ├── vo/                       # 响应 VO
│       │   │   └── enums/                    # SessionStatus / ReportStatus / MessageRole
│       │   ├── llm/                          # ★ 大模型统一服务层
│       │   │   ├── LlmService.java           # 统一接口（provider/chat/stream）
│       │   │   ├── DeepSeekServiceImpl.java  # DeepSeek 实现
│       │   │   ├── GlmServiceImpl.java       # 智谱 GLM 实现
│       │   │   ├── LlmGateway.java           # 门面：配置选型 + 降级 + 统计 + 场景方法
│       │   │   ├── LlmPrompts.java           # 四大场景提示词模板
│       │   │   ├── config/LlmProperties.java # llm.* yml 配置绑定
│       │   │   ├── support/                  # AbstractOpenAIService(HTTP+超时) / LlmUsageStats
│       │   │   └── model/                    # ChatMessage / LlmChatRequest / LlmChatResponse / LlmStatsVO
│       │   ├── mapper/                       # MyBatis-Plus Mapper（5 实体）
│       │   ├── service/                      # 业务层（接口 + Impl，字典/消息为 IService 基础 CRUD）
│       │   │   └── DictCacheService.java     # 字典缓存访问层（读缓存/写失效）
│       │   └── websocket/                    # WebSocket 实时对话
│       │       ├── AuthHandshakeInterceptor  # 握手鉴权 + 会话绑定
│       │       ├── ChatWebSocketHandler      # 消息处理（LLM 流式逐字转发）
│       │       ├── ChatSessionManager        # 多会话隔离 + 心跳扫描
│       │       ├── HeartbeatTask             # 心跳定时任务
│       │       └── WsFrame                   # 统一 JSON 帧
│       └── resources/
│           ├── application.yml               # 全局配置
│           ├── application-dev.yml           # 开发环境
│           ├── application-prod.yml          # 生产环境
│           └── mapper/ConsultationSessionMapper.xml
└── frontend/                                 # 前端工程（Vite）
    ├── package.json                          # 含 markdown-it / highlight.js / dompurify
    ├── vite.config.js                        # 别名 + /api /ws 代理
    ├── index.html
    ├── .env.development / .env.production
    └── src/
        ├── main.js                           # 挂载 ElementPlus(中文)/Pinia/Router + highlight 主题
        ├── App.vue
        ├── api/                              # auth / consultation / chat / dict
        ├── components/
        │   ├── chat/                         # SessionList(左会话列表) / MessageBubble(气泡+打字机+Markdown) / ChatInput(输入区)
        │   └── report/ReportDetail.vue       # 报告详情三态 + 对话留痕（报告页/历史抽屉共用）
        ├── layout/MainLayout.vue             # 侧边栏 + 顶栏框架
        ├── router/index.js                   # 路由 + 登录守卫
        ├── stores/                           # user.js(Pinia 用户) / chat.js(Pinia 会话+WS 状态机)
        ├── utils/                            # request / token / ws(断线重连+心跳) /
        │                                     # markdown(渲染+消毒+高亮) / format / session
        ├── styles/index.scss                 # 全局样式 + .markdown-body + 光标 + 滚动条
        └── views/                            # Login / Home(沉浸首页+症状入口) /
                                              # Chat(两栏聊天) / Questionnaire / ReportList(历史卡片+抽屉) / Report(详情)
```

## 全局配置文件说明

### 后端（Spring Profiles 三段式）
| 文件 | 作用 |
| --- | --- |
| `application.yml` | 公共配置：端口、MyBatis-Plus 全局（逻辑删除/驼峰）、JWT、**大模型接入层**（provider 切换 + 各家 base-url/key/model）、WebSocket 路径/心跳、**缓存后端 `spring.cache.type: redis`**、CORS |
| `application-dev.yml` | 开发环境：MySQL / Redis 连接、SQL 日志级别（debug），敏感项均支持 `${ENV:默认值}` 覆盖 |
| `application-prod.yml` | 生产环境：连接池调优、关闭 SQL 日志、收紧 CORS，密钥强制从环境变量注入 |

**大模型切换**：仅需改一处 `llm.provider: deepseek|zhipu`，并配置对应 `api-key`（建议注入环境变量 `LLM_DEEPSEEK_API_KEY` / `LLM_ZHIPU_API_KEY`）。

### 前端（Vite .env）
| 文件 | 变量 | 说明 |
| --- | --- | --- |
| `.env.development` | `VITE_API_BASE=/api` | REST 前缀，经 Vite 代理转发到 `http://localhost:8080` |
| | `VITE_WS_URL=ws://localhost:8080/ws/chat` | WebSocket 直连地址 |
| `.env.production` | `VITE_API_BASE=/api` / `VITE_WS_URL=wss://…` | 生产经 Nginx 反代同域，走 `wss://` |

## 快速启动

### 前置依赖
- JDK 17+、Maven 3.8+
- MySQL 8.0、Redis 6+
- Node.js 18+（Vite 6）

### 1. 初始化数据库
```bash
mysql -uroot -p < backend/sql/init.sql
```
首次启动时 `DataInitializer` 自动创建管理员 `admin / 123456` 及默认问卷。

### 2. 启动后端
```bash
cd backend
mvn spring-boot:run
```
默认端口 `8080`。接口前缀 `/api`，WS 通道 `/ws/chat?token=<jwt>`。

### 3. 启动前端
```bash
cd frontend
npm install
npm run dev
```
默认 `http://localhost:5173`，`/api` 与 `/ws` 已配置代理转发。

## 冒烟测试

后端已内置 **H2 内存库冒烟测试**，无需本地 MySQL / Redis 即可运行：
```bash
cd backend
mvn test
```
覆盖：Spring 上下文装配、LLM 默认路由（DeepSeek）、种子数据（admin/问卷 5 题/**科室 12 症状 25**）、
BCrypt+JWT 登录、会话创建与分页 XML SQL、消息持久化查询、症状字典匹配科室、
会话结束推荐科室、报告归属校验与 VO 映射。
前端验证：`npm run build`（Vite 构建产物）。

## 主要接口一览

| 方法 | 路径 | 说明 |
| --- | --- | --- |
| POST | `/api/auth/register` | 注册 |
| POST | `/api/auth/login` | 登录（返回 JWT） |
| POST | `/api/auth/guest` | 游客登录（免密发令牌） |
| GET | `/api/auth/me` | 当前用户信息 |
| GET | `/api/questionnaire/current` | 获取启用问卷 |
| POST | `/api/questionnaire/submit` | 提交问卷（创建会话 + 异步生成报告） |
| POST | `/api/consultation/session` | 创建在线咨询会话 |
| GET | `/api/consultation/list` | 我的问诊会话 |
| GET | `/api/consultation/{id}` | 会话/报告详情（含对话留痕） |
| POST | `/api/consultation/{id}/regenerate` | 重新生成报告 |
| POST | `/api/consultation/{id}/finish` | 结束会话并推荐科室 |
| POST | `/api/chat/send` | AI 对话（非流式，消息入库） |
| GET | `/api/chat/history` | 会话历史（数据库） |
| GET | `/api/dict/departments` `/api/dict/symptoms` | 科室 / 症状字典（公共只读，游客可访问） |
| GET | `/api/llm/stats` | 大模型调用统计（次数/成功率/token） |
| WS | `/ws/chat?token=&sessionId=` | AI 实时流式对话（握手鉴权 + 会话绑定 + 心跳） |

## 核心设计要点

1. **分层架构**：controller → service → mapper 单向依赖；domain 收拢 entity/dto/vo/enums；config 统一基础设施。
2. **持久化模型（医疗留痕）**：`consultation_session`（会话：主诉/推荐科室/风险/报告）+ `consultation_message`（用户与 AI 消息全量入库，含 token 用量）；`department_dict` / `symptom_dict` 支撑智能导诊。
3. **大模型统一服务层**：`LlmService` 统一接口（`provider()/chat()/stream()`），`DeepSeekServiceImpl`/`GlmServiceImpl` 双实现，
   `AbstractOpenAIService` 抽象 OpenAI 兼容协议公共逻辑（RestClient 同步 + WebClient SSE 流式，超时来自 `llm.timeout-seconds`）；
   `LlmGateway` 门面按 `llm.provider` 选型，主提供商失败自动**降级**到备用（`llm.fallback-enabled`），
   并统计调用次数/成功率/token（`LlmUsageStats`，`GET /api/llm/stats` 查询）；
   `LlmPrompts` 统一管理「实时问诊 / 症状预判 / 科室推荐 / 问诊报告」四大场景提示词模板。
4. **实时问诊 WebSocket**：`AuthHandshakeInterceptor` 在握手阶段校验 JWT 身份并绑定会话（`ChatSessionManager` 按 userId+sessionId 隔离，支持单用户多会话）；
   统一 JSON 帧 `WsFrame`（type/content/sessionId/timestamp）；消息经 `ChatService.stream()` 订阅 LLM SSE 增量**逐字推送**，完整回复结束后持久化 AI 消息；
   应用层心跳 ping/pong + `HeartbeatTask` 周期扫描（`websocket.heartbeat-interval-seconds` / `heartbeat-timeout-seconds`），超时自动断开。
5. **异步报告生成**：问卷提交后创建会话，`@Async("llmExecutor")` 调 LLM 生成结构化 JSON 报告（风险/科室/要点）写入会话，前端轮询状态，不阻塞请求。
6. **字典导诊**：结束在线咨询时基于症状字典对全部对话做关键词命中计分，推荐最高分科室并归档会话。
7. **RESTful 与统一返回**：`Result<T>` 统一响应体 + `ResultCode` 统一异常码 + `GlobalExceptionHandler` 全局兜底；
   JSR-303 参数校验（DTO 校验 + 路径参数 `@Positive`）+ CORS 跨域。
8. **接口访问日志**：`AccessLogFilter` 记录方法 / 路径 / 查询参数 / 登录用户（JwtInterceptor 写入）/ 响应状态 / 耗时，
   4xx/5xx 额外输出响应体片段便于排查。
9. **安全基线**：JWT 拦截器（字典与登录接口白名单）+ BCrypt 密码 + 全局逻辑删除；密钥与 Key 均环境变量注入。
10. **Redis 缓存**：静态字典走 `DictCacheService`（Spring Cache，TTL 24h，独立类规避 self-invocation 绕过代理）；
    会话状态 `ConsultationSessionServiceImpl.getById/updateById` 缓存 + 写失效（TTL 10min）；WebSocket 连接信息写 Redis hash
    （`ws:session:{sessionId}`，多实例可观测）。**Cache-Aside + 写失效**保障缓存与数据库一致性，Redis 不可用时读兜底 DB。
11. **接口限流**：`@RateLimit` 注解 + `RateLimitAspect` 切面，基于 **Redis Lua 原子脚本** 固定窗口计数（可按用户/IP 维度），
    超限返回 HTTP 429；`ChatController.send`、`ConsultationController.finish/regenerate`、WS 消息均已接入；Redis 不可用时 fail-open 放行保证可用。
