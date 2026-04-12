# Requirements Document

## Introduction

本功能对现有金融助手项目（Spring Boot 3.2 + Vue 3）进行全面的安全加固与代码质量提升。涵盖六个方向：安全问题修复（CORS 环境变量化、输入校验、登录速率限制）、代码质量提升（事务管理、日志记录、异常兜底日志）、Mock 数据隔离（Spring Profile 隔离、接入真实 MySQL 数据源）、前端改进（搜索防抖、错误提示、收藏/历史同步后端）、API 文档补充（Knife4j 注解）、缓存与分页（Redis 缓存股票数据、搜索历史与收藏分页）。

## Glossary

- **System**: 金融助手后端服务（Spring Boot 3.2）
- **Frontend**: 金融助手前端应用（Vue 3 + Pinia）
- **CorsConfig**: 后端 CORS 跨域配置组件
- **RateLimiter**: 登录速率限制组件（基于 Redis 计数器）
- **UserService**: 用户业务逻辑服务
- **StockService**: 股票数据业务逻辑服务
- **GlobalExceptionHandler**: 全局异常处理器
- **SearchComponent**: 前端搜索框组件
- **UserStore**: 前端 Pinia 用户状态管理 Store
- **MockProfile**: Spring Profile `dev`，用于隔离 Mock 数据
- **ProdProfile**: Spring Profile `prod`，用于接入真实数据源
- **RedisCache**: Redis 缓存层，用于缓存股票数据
- **PageResult**: 分页结果封装对象，包含 `records`、`total`、`page`、`size` 字段

---

## Requirements

### Requirement 1: CORS 配置环境变量化

**User Story:** As a 运维工程师, I want CORS 允许的源地址从环境变量读取, so that 不同部署环境（开发/生产）无需修改代码即可切换允许的前端域名。

#### Acceptance Criteria

1. THE CorsConfig SHALL 从环境变量 `CORS_ALLOWED_ORIGINS` 读取允许的源地址列表，多个地址以英文逗号分隔。
2. WHEN 环境变量 `CORS_ALLOWED_ORIGINS` 未设置时，THE CorsConfig SHALL 使用默认值 `http://localhost:5173`。
3. THE CorsConfig SHALL 不在源代码中硬编码任何具体的域名地址。
4. WHEN 配置了多个允许源时，THE CorsConfig SHALL 对列表中每个源地址分别调用 `addAllowedOrigin`。

---

### Requirement 2: 后端接口输入校验加固

**User Story:** As a 安全工程师, I want 所有接收用户输入的接口都有严格的参数校验, so that 防止恶意超长字符串、空值等非法输入进入业务逻辑。

#### Acceptance Criteria

1. THE LoginRequest SHALL 对 `username` 字段施加 `@Size(max = 50)` 约束，超出时返回 400 错误。
2. THE LoginRequest SHALL 对 `password` 字段施加 `@Size(max = 100)` 约束，超出时返回 400 错误。
3. THE FavoriteRequest SHALL 对 `stockCode` 字段施加 `@Size(max = 20)` 约束，超出时返回 400 错误。
4. THE FavoriteRequest SHALL 对 `stockName` 字段施加 `@Size(max = 100)` 约束，超出时返回 400 错误。
5. WHEN 搜索接口收到 `keyword` 参数时，THE StockController SHALL 校验 `keyword` 长度不超过 50 个字符，超出时返回 400 错误。
6. IF 任意校验失败，THEN THE GlobalExceptionHandler SHALL 返回 HTTP 400 状态码及包含字段名和错误描述的 JSON 响应。

---

### Requirement 3: 登录接口速率限制

**User Story:** As a 安全工程师, I want 登录接口对同一 IP 的请求频率进行限制, so that 防止暴力破解攻击。

#### Acceptance Criteria

1. WHEN 同一 IP 地址在 1 分钟内登录失败次数达到 5 次时，THE RateLimiter SHALL 拒绝该 IP 后续的登录请求，并返回 HTTP 429 状态码及提示信息 `"登录尝试过于频繁，请1分钟后重试"`。
2. THE RateLimiter SHALL 使用 Redis 存储各 IP 的失败计数，键格式为 `login:fail:{ip}`，TTL 为 60 秒。
3. WHEN 用户登录成功时，THE RateLimiter SHALL 清除该 IP 对应的失败计数键。
4. THE System SHALL 从 `X-Forwarded-For` 请求头优先获取客户端 IP，若不存在则使用 `HttpServletRequest.getRemoteAddr()`。

---

### Requirement 4: 写操作事务管理

**User Story:** As a 后端开发者, I want 所有涉及数据库写操作的 Service 方法都加上事务注解, so that 保证数据一致性，避免部分写入导致数据不一致。

#### Acceptance Criteria

1. THE UserService SHALL 在 `register` 方法上标注 `@Transactional`，确保用户插入操作在事务中执行。
2. THE UserService SHALL 在 `addFavorite` 方法上标注 `@Transactional`，确保收藏插入操作在事务中执行。
3. THE UserService SHALL 在 `removeFavorite` 方法上标注 `@Transactional`，确保收藏删除操作在事务中执行。
4. THE StockService SHALL 在 `searchStocks` 方法上标注 `@Transactional`，确保搜索历史插入操作在事务中执行。
5. WHEN 事务内任意数据库操作抛出运行时异常时，THE System SHALL 回滚该事务内的所有数据库变更。

---

### Requirement 5: 日志记录补充

**User Story:** As a 运维工程师, I want 关键业务事件（登录失败、异常情况）都有结构化日志输出, so that 便于问题排查和安全审计。

#### Acceptance Criteria

1. WHEN 用户登录失败时，THE UserService SHALL 以 `WARN` 级别记录日志，内容包含用户名和失败原因（不含密码明文）。
2. WHEN 未捕获的异常到达 GlobalExceptionHandler 时，THE GlobalExceptionHandler SHALL 以 `ERROR` 级别记录异常堆栈信息。
3. WHEN 业务异常（BusinessException）到达 GlobalExceptionHandler 时，THE GlobalExceptionHandler SHALL 以 `WARN` 级别记录异常码和消息。
4. WHEN JWT 令牌验证失败时，THE JwtInterceptor SHALL 以 `WARN` 级别记录失败原因和请求路径。
5. THE System SHALL 使用 SLF4J + Logback 进行日志记录，不直接使用 `System.out.println`。

---

### Requirement 6: Mock 数据 Profile 隔离

**User Story:** As a 后端开发者, I want Mock 数据仅在 `dev` Profile 下激活, so that 生产环境自动使用真实数据库数据，避免 Mock 数据污染生产。

#### Acceptance Criteria

1. THE MockProfile SHALL 通过 `@Profile("dev")` 注解标注包含静态 Mock 数据的 `StockServiceImpl` 实现类。
2. WHEN Spring Profile 为 `prod` 时，THE System SHALL 加载基于 MyBatis Plus 查询真实 MySQL 数据的 `StockServiceImpl` 实现类。
3. THE ProdProfile 实现类 SHALL 通过 `StockBasicMapper` 查询 `stock_basic` 表获取股票列表和详情。
4. THE ProdProfile 实现类 SHALL 通过 `StockBasicMapper` 的 `LIKE` 查询实现股票搜索功能。
5. THE System SHALL 在 `application.yml` 中通过 `spring.profiles.active` 属性控制激活的 Profile，默认值为 `dev`。

---

### Requirement 7: 前端搜索防抖

**User Story:** As a 前端开发者, I want 搜索框的输入事件经过防抖处理, so that 避免用户每次击键都触发后端请求，减少不必要的网络开销。

#### Acceptance Criteria

1. THE SearchComponent SHALL 在用户停止输入 300 毫秒后才触发搜索请求。
2. WHEN 用户在 300 毫秒内连续输入时，THE SearchComponent SHALL 取消前一个待执行的搜索定时器，仅保留最新的。
3. THE SearchComponent SHALL 在路由参数 `q` 变化时重置防抖计时器。
4. WHEN 搜索关键词为空时，THE SearchComponent SHALL 立即清空搜索结果，不发起网络请求。

---

### Requirement 8: 前端搜索错误提示

**User Story:** As a 用户, I want 搜索失败时看到明确的错误提示, so that 了解当前状态并知道如何处理。

#### Acceptance Criteria

1. WHEN 搜索请求返回网络错误或后端 5xx 错误时，THE SearchComponent SHALL 显示错误提示文案 `"搜索失败，请稍后重试"`。
2. WHEN 搜索请求成功但结果为空时，THE SearchComponent SHALL 显示提示文案 `"未找到与"{keyword}"相关的搜索结果"`。
3. THE SearchComponent SHALL 在新的搜索请求发起时清除上一次的错误提示。
4. WHEN 搜索处于加载状态时，THE SearchComponent SHALL 显示加载指示文案 `"搜索中..."`，并隐藏错误提示。

---

### Requirement 9: 收藏与历史记录同步后端

**User Story:** As a 用户, I want 我的收藏和搜索历史持久化到后端数据库, so that 更换设备或刷新页面后数据不丢失。

#### Acceptance Criteria

1. WHEN 已登录用户点击收藏按钮时，THE UserStore SHALL 调用后端 `POST /api/user/favorite` 接口同步收藏数据。
2. WHEN 已登录用户取消收藏时，THE UserStore SHALL 调用后端 `DELETE /api/user/favorite/{stockCode}` 接口同步删除。
3. WHEN 用户登录成功后，THE UserStore SHALL 调用后端 `GET /api/user/favorites` 接口加载收藏列表，并同步到本地状态。
4. WHEN 用户登录成功后，THE UserStore SHALL 调用后端 `GET /api/user/history` 接口加载搜索历史，并同步到本地状态。
5. IF 后端同步请求失败，THEN THE UserStore SHALL 保留本地状态不变，并向调用方抛出错误。

---

### Requirement 10: Knife4j API 文档注解

**User Story:** As a 前端开发者, I want 后端接口有完整的 Swagger/Knife4j 注解, so that 可以通过 Knife4j UI 直接查看接口说明、参数描述和响应示例。

#### Acceptance Criteria

1. THE UserController SHALL 在类级别标注 `@Tag(name = "用户管理")`，在每个方法上标注 `@Operation(summary = "...")`。
2. THE StockController SHALL 在类级别标注 `@Tag(name = "股票数据")`，在每个方法上标注 `@Operation(summary = "...")`。
3. THE CompareController SHALL 在类级别标注 `@Tag(name = "财报对比")`，在每个方法上标注 `@Operation(summary = "...")`。
4. WHEN 接口包含路径参数或查询参数时，THE System SHALL 使用 `@Parameter(description = "...")` 注解描述参数含义。
5. THE LoginRequest SHALL 在每个字段上标注 `@Schema(description = "...")` 注解描述字段含义。

---

### Requirement 11: 搜索历史与收藏分页

**User Story:** As a 用户, I want 搜索历史和收藏列表支持分页查询, so that 数据量大时不会一次性加载全部数据导致性能问题。

#### Acceptance Criteria

1. THE UserService SHALL 提供 `getFavorites(Long userId, int page, int size)` 方法，返回 `PageResult<Favorite>` 分页结果。
2. THE UserService SHALL 提供 `getHistory(Long userId, int page, int size)` 方法，返回 `PageResult<SearchHistory>` 分页结果。
3. WHEN `page` 参数小于 1 或 `size` 参数小于 1 时，THE System SHALL 返回 HTTP 400 错误。
4. WHEN `size` 参数大于 100 时，THE System SHALL 将 `size` 截断为 100。
5. THE PageResult SHALL 包含 `records`（当前页数据列表）、`total`（总记录数）、`page`（当前页码）、`size`（每页大小）四个字段。

---

### Requirement 12: Redis 缓存股票数据

**User Story:** As a 后端开发者, I want 股票列表和详情数据缓存到 Redis, so that 减少数据库查询压力，提升接口响应速度。

#### Acceptance Criteria

1. WHEN 请求股票列表时，THE StockService SHALL 优先从 Redis 键 `stock:list` 读取缓存数据，缓存命中时直接返回，不查询数据库。
2. WHEN Redis 缓存未命中时，THE StockService SHALL 查询数据库并将结果写入 Redis，TTL 为 300 秒。
3. WHEN 请求股票详情时，THE StockService SHALL 优先从 Redis 键 `stock:detail:{code}` 读取缓存，缓存命中时直接返回。
4. WHEN Redis 缓存未命中时，THE StockService SHALL 查询数据库并将结果写入 Redis，TTL 为 300 秒。
5. IF Redis 连接不可用时，THEN THE StockService SHALL 降级直接查询数据库，不抛出异常中断请求。
6. THE System SHALL 使用 Spring Cache（`@Cacheable`）或手动 `RedisTemplate` 操作实现缓存逻辑，序列化格式为 JSON。
