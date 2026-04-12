# Implementation Plan: security-and-quality-improvements

## Overview

按六大方向对金融助手项目进行增量改造：安全加固、代码质量、Mock 隔离、前端改进、API 文档、缓存与分页。所有改动向后兼容，不破坏现有接口契约。

## Tasks

- [x] 1. 安全加固：CORS 配置环境变量化
  - [x] 1.1 修改 `CorsConfig.java`，用 `@Value("${cors.allowed-origins:http://localhost:5173}")` 注入允许源，按逗号分割后逐一调用 `addAllowedOrigin`，删除硬编码域名
    - _Requirements: 1.1, 1.2, 1.3, 1.4_
  - [x] 1.2 修改 `application.yml`，新增 `cors.allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}` 配置项，同时新增 `spring.profiles.active: ${SPRING_PROFILES_ACTIVE:dev}`
    - _Requirements: 1.1, 6.5_
  - [x] 1.3 在 `CorsConfigPropertyTest.java` 中编写属性测试
    - **Property 1: CORS 多源解析正确性**
    - 对任意逗号分隔的源地址字符串，解析后每个子串均被独立添加，列表长度等于元素数量
    - **Validates: Requirements 1.1, 1.4**

- [x] 2. 安全加固：后端接口输入校验加固
  - [x] 2.1 修改 `LoginRequest.java`，在 `username` 加 `@Size(max = 50)`，在 `password` 加 `@Size(max = 100)`；修改 `FavoriteRequest.java`，在 `stockCode` 加 `@Size(max = 20)`，在 `stockName` 加 `@Size(max = 100)`
    - _Requirements: 2.1, 2.2, 2.3, 2.4_
  - [x] 2.2 修改 `StockController.java`，类上加 `@Validated`，`searchStocks` 的 `keyword` 参数加 `@Size(max = 50, message = "关键词长度不能超过50个字符")`
    - _Requirements: 2.5_
  - [x] 2.3 在 `InputValidationPropertyTest.java` 中编写属性测试
    - **Property 2: 超长输入字段被拒绝**
    - 对任意超过字段最大长度的字符串输入，系统返回 HTTP 400，响应体包含字段名和错误描述
    - **Validates: Requirements 2.1, 2.2, 2.3, 2.4, 2.5, 2.6**

- [x] 3. 安全加固：登录接口速率限制
  - [x] 3.1 新建 `RateLimitInterceptor.java`，注入 `RedisTemplate<String, Object>`；`preHandle` 中仅对 `POST /api/user/login` 生效，读取 `X-Forwarded-For` 或 `getRemoteAddr()` 获取 IP，检查 Redis 键 `login:fail:{ip}` 计数，≥5 时返回 HTTP 429 及提示信息 `"登录尝试过于频繁，请1分钟后重试"`
    - _Requirements: 3.1, 3.2, 3.4_
  - [x] 3.2 修改 `WebMvcConfig.java`，注入 `RateLimitInterceptor` 并注册，仅匹配 `/api/user/login`，顺序在 `JwtInterceptor` 之前
    - _Requirements: 3.1_
  - [x] 3.3 修改 `UserServiceImpl.login()`，登录失败时执行 `redisTemplate.opsForValue().increment("login:fail:{ip}", 1)` 并设置 TTL 60s（需通过参数或 ThreadLocal 传入 IP）；登录成功时执行 `redisTemplate.delete("login:fail:{ip}")` 清除计数
    - 注意：IP 可通过在 `RateLimitInterceptor` 中将 IP 写入 `request.setAttribute("clientIp", ip)` 后在 Service 层读取，或直接在 Interceptor 层完成计数逻辑（推荐后者，Service 只负责清除）
    - _Requirements: 3.2, 3.3_
  - [ ] 3.4 在 `RateLimitInterceptorPropertyTest.java` 中编写属性测试
    - **Property 3: 速率限制触发后拒绝请求**
    - 对任意 IP，60s 内失败 5 次后，后续请求返回 429
    - **Property 4: 登录成功清除速率限制计数**
    - 成功登录后 Redis 键 `login:fail:{ip}` 被删除
    - **Property 5: X-Forwarded-For 头优先于 RemoteAddr**
    - 请求头含非空 `X-Forwarded-For` 时，提取的 IP 等于该头第一个值
    - **Validates: Requirements 3.1, 3.2, 3.3, 3.4**

- [~] 4. Checkpoint — 安全加固阶段
  - 确保所有测试通过，如有疑问请向用户确认。

- [ ] 5. 代码质量：写操作加 @Transactional 与日志记录
  - [~] 5.1 修改 `UserServiceImpl.java`：在 `register`、`addFavorite`、`removeFavorite` 方法上加 `@Transactional`；在类顶部加 `private static final Logger log = LoggerFactory.getLogger(UserServiceImpl.class)`；`register` 用户名重复时加 `log.warn`；`login` 失败时加 `log.warn("登录失败 username={} reason={}", username, reason)`（不含密码明文）
    - _Requirements: 4.1, 4.2, 4.3, 5.1, 5.5_
  - [~] 5.2 修改 `GlobalExceptionHandler.java`：加 SLF4J Logger；`handleException` 加 `log.error("未捕获异常", e)`；`handleBusinessException` 加 `log.warn("业务异常 code={} msg={}", e.getCode(), e.getMessage())`
    - _Requirements: 5.2, 5.3, 5.5_
  - [~] 5.3 修改 `JwtInterceptor.java`：加 SLF4J Logger；各 catch 分支及无 token 分支加 `log.warn("JWT验证失败: {} path={}", reason, request.getRequestURI())`
    - _Requirements: 5.4, 5.5_
  - [ ]* 5.4 在 `UserServicePropertyTest.java` 中补充属性测试
    - **Property 6: 事务回滚保证数据一致性**
    - 写操作（register、addFavorite、removeFavorite）抛出运行时异常时，数据库状态与操作前一致
    - **Validates: Requirements 4.5**

- [ ] 6. Mock 数据 Profile 隔离
  - [~] 6.1 修改 `StockServiceImpl.java`，在类上加 `@Profile("dev")` 注解，保持现有 Mock 数据逻辑不变
    - _Requirements: 6.1_
  - [~] 6.2 新建 `PageResult.java`（`com.financial.assistant.dto` 包），包含 `records`、`total`、`page`、`size` 四个字段，加 `@Data`、`@AllArgsConstructor`、`@NoArgsConstructor`
    - _Requirements: 11.5_
  - [~] 6.3 新建 `StockServiceProdImpl.java`（`@Profile("prod")`），注入 `StockBasicMapper`、`SearchHistoryMapper`、`RedisTemplate<String, Object>`；实现 `getStockList()`（先查 Redis `stock:list`，miss 则查 MySQL 写缓存 TTL 300s）；实现 `getStockDetail(code)`（先查 Redis `stock:detail:{code}`，miss 则查 MySQL 写缓存）；实现 `searchStocks(keyword, userId)`（加 `@Transactional`，LIKE 查询，记录搜索历史）；Redis 不可用时 try-catch 降级直接查 MySQL，`log.warn` 记录
    - _Requirements: 6.2, 6.3, 6.4, 12.1, 12.2, 12.3, 12.4, 12.5, 12.6_
  - [ ]* 6.4 在 `StockServiceProdPropertyTest.java` 中编写属性测试
    - **Property 7: 搜索结果包含关键词**
    - 任意非空关键词，返回的每条记录 `name` 或 `code` 包含该关键词
    - **Validates: Requirements 6.4**
  - [ ]* 6.5 在 `StockCachePropertyTest.java` 中编写属性测试
    - **Property 16: 缓存命中时不查询数据库**
    - Redis 键存在时，不执行数据库查询
    - **Property 17: 缓存 miss 后写入 Redis 并设置 TTL**
    - 缓存未命中后，写入 Redis 且 TTL ≈ 300s（±5s）
    - **Property 18: Redis 不可用时降级查询数据库**
    - Redis 抛出连接异常时，接口正常返回数据库结果，不向调用方抛出 Redis 异常
    - **Validates: Requirements 12.1, 12.2, 12.3, 12.4, 12.5**

- [ ] 7. 分页支持
  - [~] 7.1 修改 `UserService.java` 接口，新增 `PageResult<Favorite> getFavorites(Long userId, int page, int size)` 和 `PageResult<SearchHistory> getHistory(Long userId, int page, int size)` 方法（保留旧方法签名或直接替换，与 Controller 保持一致）
    - _Requirements: 11.1, 11.2_
  - [~] 7.2 修改 `UserServiceImpl.java`，实现上述两个分页方法：使用 MyBatis Plus `Page<T>` 对象执行分页查询，将结果封装为 `PageResult<T>` 返回；`size > 100` 时截断为 100
    - _Requirements: 11.1, 11.2, 11.4_
  - [~] 7.3 修改 `UserController.java`，`getFavorites` 和 `getHistory` 接口新增 `@RequestParam(defaultValue = "1") int page` 和 `@RequestParam(defaultValue = "20") int size` 参数；`size = Math.min(size, 100)`；`page < 1 || size < 1` 时抛出 `BusinessException(400, "分页参数非法")`；返回类型改为 `Result<PageResult<Favorite>>` / `Result<PageResult<SearchHistory>>`
    - _Requirements: 11.1, 11.2, 11.3, 11.4_
  - [ ]* 7.4 在 `PageResultPropertyTest.java` 中编写属性测试
    - **Property 14: 分页结果结构完整性**
    - 有效分页参数（page ≥ 1，1 ≤ size ≤ 100）时，返回的 `PageResult` 包含四个字段，且 `page`/`size` 与请求参数一致
    - **Property 15: 分页 size 超限截断为 100**
    - `size > 100` 时，实际查询 size 和返回的 `PageResult.size` 均为 100
    - **Validates: Requirements 11.1, 11.2, 11.4, 11.5**

- [~] 8. Checkpoint — 后端改造阶段
  - 确保所有后端测试通过，如有疑问请向用户确认。

- [ ] 9. API 文档：Knife4j 注解补全
  - [~] 9.1 修改 `UserController.java`，类上加 `@Tag(name = "用户管理")`，每个方法加 `@Operation(summary = "...")`，路径/查询参数加 `@Parameter(description = "...")`；修改 `LoginRequest.java`，每个字段加 `@Schema(description = "...")`
    - _Requirements: 10.1, 10.4, 10.5_
  - [~] 9.2 修改 `StockController.java`，类上加 `@Tag(name = "股票数据")`，每个方法加 `@Operation(summary = "...")`，路径/查询参数加 `@Parameter(description = "...")`
    - _Requirements: 10.2, 10.4_
  - [~] 9.3 修改 `CompareController.java`，类上加 `@Tag(name = "财报对比")`，每个方法加 `@Operation(summary = "...")`
    - _Requirements: 10.3_

- [ ] 10. 前端改进：auth.js 新增收藏/历史 API 方法
  - [~] 10.1 修改 `src/api/auth.js`，新增 `addFavorite(stockCode, stockName)`（POST `/user/favorite`）、`removeFavorite(stockCode)`（DELETE `/user/favorite/{stockCode}`）、`getFavorites()`（GET `/user/favorites`）、`getHistory()`（GET `/user/history`）四个导出函数
    - _Requirements: 9.1, 9.2, 9.3, 9.4_
  - [ ]* 10.2 在 `src/api/__tests__/auth.test.js` 中补充单元测试
    - 验证四个新增方法的请求方法、URL、参数格式正确
    - _Requirements: 9.1, 9.2, 9.3, 9.4_

- [ ] 11. 前端改进：UserStore 同步收藏/历史到后端
  - [~] 11.1 修改 `src/stores/user.js`，从 `@/api/auth.js` 导入新增的四个 API 函数；`login` action 成功后调用 `syncFromBackend()` 加载收藏和历史；`addFavorite` 改为 async，先调用 `apiFavorite` 同步后端再更新本地状态，后端失败时保留本地状态并抛出错误；`removeFavorite` 改为 async，先调用 `apiRemoveFavorite` 再更新本地状态；新增 `syncFromBackend()` action，并行调用 `getFavorites()` 和 `getHistory()` 并同步到 `this.favorites` / `this.history`
    - _Requirements: 9.1, 9.2, 9.3, 9.4, 9.5_
  - [ ]* 11.2 在 `src/stores/__tests__/user.test.js` 中编写属性测试（使用 `@fast-check/vitest`）
    - **Property 11: 收藏操作同步后端**
    - 任意已登录用户调用 `addFavorite`/`removeFavorite` 时，对应后端 API 被调用
    - **Property 12: 登录后同步收藏与历史**
    - 成功登录后，`favorites` 和 `history` 等于后端返回数据
    - **Property 13: 后端同步失败保留本地状态**
    - 后端 API 失败时，`favorites` 保持操作前状态不变，错误被抛出
    - **Validates: Requirements 9.1, 9.2, 9.3, 9.4, 9.5**

- [ ] 12. 前端改进：SearchResultsView 防抖与错误提示
  - [~] 12.1 修改 `src/views/SearchResultsView.vue`：新增 `errorMsg` ref；`doSearch` 失败时（catch 块）设置 `errorMsg = "搜索失败，请稍后重试"`，不再降级到本地数据；新请求发起时清除 `errorMsg`；`loading` 为 true 时不显示 `errorMsg`；模板中加入错误提示 `<p v-if="errorMsg && !loading">{{ errorMsg }}</p>`
    - _Requirements: 8.1, 8.3, 8.4_
  - [~] 12.2 在 `SearchResultsView.vue` 中将 `watch(keyword, doSearch)` 替换为防抖实现：声明 `let debounceTimer = null`；`watch(keyword, (newVal) => { clearTimeout(debounceTimer); if (!newVal.trim()) { searchResults.value = []; errorMsg.value = ''; return; } debounceTimer = setTimeout(() => doSearch(), 300) })`
    - _Requirements: 7.1, 7.2, 7.3, 7.4_
  - [ ]* 12.3 在 `src/views/__tests__/SearchResultsView.test.js` 中编写属性测试（使用 `@fast-check/vitest`）
    - **Property 8: 防抖仅触发一次搜索**
    - 300ms 内多次关键词变化，最终只触发一次搜索，使用最后一次输入值
    - **Property 9: 搜索错误时显示错误提示**
    - API 抛出异常时，`errorMsg` 被设置为指定文案，新请求发起时被清除
    - **Property 10: 加载状态与错误提示互斥**
    - `loading` 为 true 时，错误提示不可见
    - **Validates: Requirements 7.1, 7.2, 7.3, 7.4, 8.1, 8.3, 8.4**

- [~] 13. Final Checkpoint — 确保所有测试通过
  - 确保所有后端（jqwik）和前端（Vitest）测试通过，如有疑问请向用户确认。

## Notes

- 标注 `*` 的子任务为可选测试任务，可跳过以加快 MVP 交付
- 每个任务均引用具体需求编号，便于追溯
- 后端属性测试使用 jqwik（已在 pom.xml 配置），前端属性测试使用 `@fast-check/vitest`
- `StockServiceProdImpl` 仅在 `prod` Profile 下激活，`dev` 环境不受影响
- 分页接口变更需同步更新 `UserService` 接口、`UserServiceImpl` 实现和 `UserController`
