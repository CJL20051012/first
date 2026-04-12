# Design Document

## Feature: security-and-quality-improvements

---

## Overview

本设计文档描述对金融助手项目（Spring Boot 3.2 + Vue 3）进行安全加固与代码质量提升的技术方案。改进涵盖 12 个方向，分为六大类：

1. **安全加固**：CORS 环境变量化、输入校验、登录速率限制
2. **代码质量**：事务管理、日志记录
3. **环境隔离**：Mock 数据 Profile 隔离
4. **前端改进**：搜索防抖、错误提示、收藏/历史同步后端
5. **API 文档**：Knife4j 注解补全
6. **性能优化**：Redis 缓存、分页查询

所有改动均为增量修改，不破坏现有接口契约，向后兼容。

---

## Architecture

### 整体架构图

```mermaid
graph TB
    subgraph Frontend["前端 (Vue 3 + Pinia)"]
        SearchComp["SearchResultsView\n(防抖 + 错误提示)"]
        UserStore["UserStore\n(收藏/历史同步后端)"]
    end

    subgraph Backend["后端 (Spring Boot 3.2)"]
        CorsFilter["CorsFilter\n(环境变量化)"]
        RateLimiter["RateLimitInterceptor\n(Redis 计数)"]
        JwtInterceptor["JwtInterceptor\n(WARN 日志)"]
        Controllers["Controllers\n(Knife4j 注解)"]
        UserService["UserServiceImpl\n(@Transactional + 日志)"]
        StockServiceDev["StockServiceImpl\n(@Profile('dev') Mock)"]
        StockServiceProd["StockServiceProdImpl\n(@Profile('prod') MySQL)"]
        GlobalEH["GlobalExceptionHandler\n(ERROR/WARN 日志)"]
        RedisCache["Redis 缓存层\n(stock:list, stock:detail:{code})"]
        PageResult["PageResult<T>\n(分页封装)"]
    end

    subgraph Storage["存储层"]
        MySQL[("MySQL\nstock_basic / user / favorite / search_history")]
        Redis[("Redis\nTTL 300s")]
    end

    Frontend -->|HTTP/JSON| CorsFilter
    CorsFilter --> RateLimiter
    RateLimiter --> JwtInterceptor
    JwtInterceptor --> Controllers
    Controllers --> UserService
    Controllers --> StockServiceDev
    Controllers --> StockServiceProd
    UserService --> MySQL
    StockServiceProd --> RedisCache
    RedisCache -->|miss| MySQL
    RedisCache -->|hit| Controllers
    RedisCache --> Redis
    Controllers --> GlobalEH
    Controllers --> PageResult
```

### 关键设计决策

| 决策 | 方案 | 理由 |
|------|------|------|
| 速率限制实现位置 | 独立 `RateLimitInterceptor`（Spring MVC Interceptor） | 与业务逻辑解耦，可复用 |
| Redis 缓存方式 | 手动 `RedisTemplate`（非 `@Cacheable`） | 需要精细控制降级逻辑（Redis 不可用时不抛异常） |
| Profile 隔离粒度 | 类级别 `@Profile`，接口不变 | 最小侵入，测试无需改动 |
| 分页实现 | 自定义 `PageResult<T>` + MyBatis Plus `Page<T>` | 统一响应格式，避免引入额外依赖 |
| 前端防抖 | 原生 `setTimeout`/`clearTimeout`（无需引入 lodash） | 依赖最小化 |

---

## Components and Interfaces

### 后端组件

#### 1. CorsConfig（修改）

```java
@Configuration
public class CorsConfig {
    // 从环境变量读取，默认 http://localhost:5173
    @Value("${cors.allowed-origins:http://localhost:5173}")
    private String allowedOrigins;

    @Bean
    public CorsFilter corsFilter() { ... }
}
```

`application.yml` 新增：
```yaml
cors:
  allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}
```

#### 2. RateLimitInterceptor（新增）

```java
@Component
public class RateLimitInterceptor implements HandlerInterceptor {
    // 仅拦截 POST /api/user/login
    // Redis key: login:fail:{ip}，TTL 60s，阈值 5
    // 登录成功后由 UserServiceImpl 清除 key
}
```

注册到 `WebMvcConfig`，仅匹配 `/api/user/login`。

#### 3. UserServiceImpl（修改）

- `register()`：加 `@Transactional` + SLF4J WARN 日志（用户名重复时）
- `login()`：失败时 WARN 日志（含用户名，不含密码）；成功时清除 Redis 速率限制 key
- `addFavorite()`：加 `@Transactional`
- `removeFavorite()`：加 `@Transactional`
- `getFavorites(Long userId, int page, int size)`：返回 `PageResult<Favorite>`
- `getHistory(Long userId, int page, int size)`：返回 `PageResult<SearchHistory>`

#### 4. StockServiceImpl（修改，加 @Profile("dev")）

现有实现类加 `@Profile("dev")` 注解，保持 Mock 数据不变。

#### 5. StockServiceProdImpl（新增）

```java
@Service
@Profile("prod")
@RequiredArgsConstructor
public class StockServiceProdImpl implements StockService {
    private final StockBasicMapper stockBasicMapper;
    private final SearchHistoryMapper searchHistoryMapper;
    private final RedisTemplate<String, Object> redisTemplate;

    // getStockList()：先查 Redis "stock:list"，miss 则查 MySQL 并写缓存 TTL 300s
    // getStockDetail(code)：先查 Redis "stock:detail:{code}"，miss 则查 MySQL
    // searchStocks(keyword, userId)：@Transactional，LIKE 查询，记录搜索历史
    // Redis 不可用时降级直接查 MySQL
}
```

#### 6. GlobalExceptionHandler（修改）

- `handleException(Exception e)`：加 `log.error("未捕获异常", e)`
- `handleBusinessException(BusinessException e)`：加 `log.warn("业务异常 code={} msg={}", ...)`

#### 7. JwtInterceptor（修改）

各 catch 分支加 `log.warn("JWT 验证失败: {} path={}", reason, request.getRequestURI())`

#### 8. LoginRequest / FavoriteRequest（修改）

```java
// LoginRequest
@Size(max = 50, message = "用户名长度不能超过50个字符")
private String username;

@Size(max = 100, message = "密码长度不能超过100个字符")
private String password;

// FavoriteRequest
@Size(max = 20, message = "股票代码长度不能超过20个字符")
private String stockCode;

@Size(max = 100, message = "股票名称长度不能超过100个字符")
private String stockName;
```

#### 9. StockController（修改）

搜索接口加 keyword 长度校验：
```java
@GetMapping("/search")
public Result<List<StockBasic>> searchStocks(
    @RequestParam @Size(max = 50, message = "关键词长度不能超过50个字符") String keyword,
    HttpServletRequest request) { ... }
```

类上加 `@Validated` 以启用方法参数校验。

#### 10. Knife4j 注解（修改三个 Controller）

```java
@Tag(name = "用户管理")
@RestController
public class UserController { ... }

@Tag(name = "股票数据")
@RestController
public class StockController { ... }

@Tag(name = "财报对比")
@RestController
public class CompareController { ... }
```

每个方法加 `@Operation(summary = "...")`，路径/查询参数加 `@Parameter(description = "...")`。

### 前端组件

#### 11. SearchResultsView.vue（修改）

- 新增 `errorMsg` ref，搜索失败时赋值 `"搜索失败，请稍后重试"`
- 空结果时显示 `"未找到与"{keyword}"相关的搜索结果"`（已有，确认保留）
- 加载状态显示 `"搜索中..."`（已有，确认保留）
- 新请求发起时清除 `errorMsg`
- 防抖：用 `setTimeout`/`clearTimeout` 包裹 `doSearch`，延迟 300ms

```javascript
let debounceTimer = null

watch(keyword, (newVal) => {
  clearTimeout(debounceTimer)
  if (!newVal.trim()) {
    searchResults.value = []
    errorMsg.value = ''
    return
  }
  debounceTimer = setTimeout(() => doSearch(), 300)
})
```

#### 12. UserStore（修改）

```javascript
// 新增 API 调用
import { addFavorite as apiFavorite, removeFavorite as apiRemoveFavorite,
         getFavorites, getHistory } from '@/api/auth.js'

actions: {
  async login(username, password) {
    // ... 现有逻辑 ...
    // 登录成功后同步收藏和历史
    await this.syncFromBackend()
  },
  async syncFromBackend() {
    const [favs, hist] = await Promise.all([getFavorites(), getHistory()])
    this.favorites = favs
    this.history = hist
  },
  async addFavorite(stock) {
    await apiFavorite(stock.code, stock.name)  // 先同步后端
    // 更新本地状态
  },
  async removeFavorite(code) {
    await apiRemoveFavorite(code)
    this.favorites = this.favorites.filter(item => item.code !== code)
  }
}
```

#### 13. auth.js（修改，新增收藏/历史 API）

```javascript
export function addFavorite(stockCode, stockName) {
  return apiClient.post('/user/favorite', { stockCode, stockName })
}
export function removeFavorite(stockCode) {
  return apiClient.delete(`/user/favorite/${stockCode}`)
}
export function getFavorites() {
  return apiClient.get('/user/favorites')
}
export function getHistory() {
  return apiClient.get('/user/history')
}
```

---

## Data Models

### PageResult\<T\>（新增 DTO）

```java
@Data
@AllArgsConstructor
@NoArgsConstructor
public class PageResult<T> {
    private List<T> records;   // 当前页数据
    private long total;        // 总记录数
    private int page;          // 当前页码（从 1 开始）
    private int size;          // 每页大小
}
```

### UserService 分页接口变更

```java
// 旧接口（保留，标记为 @Deprecated 或直接替换）
List<Favorite> getFavorites(Long userId);
List<SearchHistory> getHistory(Long userId);

// 新接口
PageResult<Favorite> getFavorites(Long userId, int page, int size);
PageResult<SearchHistory> getHistory(Long userId, int page, int size);
```

Controller 对应变更：

```java
@GetMapping("/favorites")
public Result<PageResult<Favorite>> getFavorites(
    HttpServletRequest request,
    @RequestParam(defaultValue = "1") int page,
    @RequestParam(defaultValue = "20") int size) {
    // size 超过 100 时截断为 100
    size = Math.min(size, 100);
    if (page < 1 || size < 1) throw new BusinessException(400, "分页参数非法");
    Long userId = (Long) request.getAttribute("userId");
    return Result.success(userService.getFavorites(userId, page, size));
}
```

### Redis 缓存键设计

| 键 | 类型 | TTL | 说明 |
|----|------|-----|------|
| `stock:list` | String (JSON) | 300s | 股票列表全量缓存 |
| `stock:detail:{code}` | String (JSON) | 300s | 单只股票详情缓存 |
| `login:fail:{ip}` | String (计数) | 60s | 登录失败计数 |

Redis 序列化配置：`RedisTemplate` 使用 `Jackson2JsonRedisSerializer`（或 `GenericJackson2JsonRedisSerializer`）。

### application.yml 变更

```yaml
spring:
  profiles:
    active: ${SPRING_PROFILES_ACTIVE:dev}

cors:
  allowed-origins: ${CORS_ALLOWED_ORIGINS:http://localhost:5173}
```

---

## Correctness Properties

*A property is a characteristic or behavior that should hold true across all valid executions of a system — essentially, a formal statement about what the system should do. Properties serve as the bridge between human-readable specifications and machine-verifiable correctness guarantees.*


### Property 1: CORS 多源解析正确性

*For any* 以英文逗号分隔的源地址字符串（如 `"http://a.com,http://b.com,http://c.com"`），将其解析后，每个子字符串都应被独立添加到 CORS 允许源列表中，且列表长度等于逗号分隔的元素数量。

**Validates: Requirements 1.1, 1.4**

---

### Property 2: 超长输入字段被拒绝

*For any* 请求体中包含超过字段最大长度限制的字符串（username > 50、password > 100、stockCode > 20、stockName > 100、keyword > 50），系统应返回 HTTP 400 状态码，且响应体包含字段名和错误描述。

**Validates: Requirements 2.1, 2.2, 2.3, 2.4, 2.5, 2.6**

---

### Property 3: 速率限制触发后拒绝请求

*For any* IP 地址，当该 IP 在 60 秒窗口内登录失败次数达到 5 次后，后续的登录请求应返回 HTTP 429 状态码，且响应消息为 `"登录尝试过于频繁，请1分钟后重试"`。

**Validates: Requirements 3.1, 3.2**

---

### Property 4: 登录成功清除速率限制计数

*For any* IP 地址，若该 IP 存在登录失败计数（Redis 键 `login:fail:{ip}`），当该 IP 成功登录后，Redis 中对应的失败计数键应被删除。

**Validates: Requirements 3.3**

---

### Property 5: X-Forwarded-For 头优先于 RemoteAddr

*For any* HTTP 请求，若请求头中包含非空的 `X-Forwarded-For` 值，速率限制组件提取到的客户端 IP 应等于该头的第一个值，而非 `HttpServletRequest.getRemoteAddr()`。

**Validates: Requirements 3.4**

---

### Property 6: 事务回滚保证数据一致性

*For any* 写操作（register、addFavorite、removeFavorite、searchStocks），若操作过程中抛出运行时异常，则该事务内已执行的所有数据库变更应被回滚，数据库状态与操作前保持一致。

**Validates: Requirements 4.5**

---

### Property 7: 搜索结果包含关键词

*For any* 非空搜索关键词，`StockServiceProdImpl.searchStocks()` 返回的每条记录，其 `name` 或 `code` 字段应包含该关键词（LIKE 语义）。

**Validates: Requirements 6.4**

---

### Property 8: 防抖仅触发一次搜索

*For any* 在 300ms 内连续发生的多次关键词变化，最终只应触发一次搜索请求，且触发时使用的是最后一次输入的关键词值。

**Validates: Requirements 7.1, 7.2, 7.3**

---

### Property 9: 搜索错误时显示错误提示

*For any* 搜索请求，若 API 调用抛出异常（网络错误或 5xx），`errorMsg` 应被设置为 `"搜索失败，请稍后重试"`，且在新请求发起时被清除。

**Validates: Requirements 8.1, 8.3**

---

### Property 10: 加载状态与错误提示互斥

*For any* 搜索状态，当 `loading` 为 `true` 时，错误提示不应显示（`errorMsg` 为空或对应 DOM 元素不可见）。

**Validates: Requirements 8.4**

---

### Property 11: 收藏操作同步后端

*For any* 已登录用户，调用 `UserStore.addFavorite(stock)` 时，应调用后端 `POST /api/user/favorite` 接口；调用 `UserStore.removeFavorite(code)` 时，应调用后端 `DELETE /api/user/favorite/{code}` 接口。

**Validates: Requirements 9.1, 9.2**

---

### Property 12: 登录后同步收藏与历史

*For any* 成功登录的用户，登录完成后 `UserStore` 的 `favorites` 和 `history` 应分别等于后端 `GET /api/user/favorites` 和 `GET /api/user/history` 返回的数据。

**Validates: Requirements 9.3, 9.4**

---

### Property 13: 后端同步失败保留本地状态

*For any* 后端 API 调用失败的情况，`UserStore` 中的 `favorites` 列表应保持操作前的状态不变，且错误应被抛出给调用方。

**Validates: Requirements 9.5**

---

### Property 14: 分页结果结构完整性

*For any* 有效的分页参数（page ≥ 1，1 ≤ size ≤ 100），`getFavorites` 和 `getHistory` 返回的 `PageResult` 对象应包含 `records`、`total`、`page`、`size` 四个字段，且 `page` 和 `size` 字段值与请求参数一致。

**Validates: Requirements 11.1, 11.2, 11.5**

---

### Property 15: 分页 size 超限截断为 100

*For any* `size` 参数大于 100 的分页请求，实际执行的查询 `size` 应被截断为 100，返回的 `PageResult.size` 字段值应为 100。

**Validates: Requirements 11.4**

---

### Property 16: 缓存命中时不查询数据库

*For any* 股票列表或股票详情请求，若 Redis 中对应键（`stock:list` 或 `stock:detail:{code}`）已存在有效缓存，则不应执行数据库查询，直接返回缓存数据。

**Validates: Requirements 12.1, 12.3**

---

### Property 17: 缓存 miss 后写入 Redis 并设置 TTL

*For any* 缓存未命中的股票列表或详情请求，查询数据库后应将结果写入 Redis 对应键，且 TTL 应约为 300 秒（允许 ±5 秒误差）。

**Validates: Requirements 12.2, 12.4**

---

### Property 18: Redis 不可用时降级查询数据库

*For any* Redis 连接不可用（抛出连接异常）的情况，股票列表和详情接口应降级直接查询数据库并返回正确数据，不向调用方抛出 Redis 相关异常。

**Validates: Requirements 12.5**

---

## Error Handling

### 后端错误处理策略

| 场景 | 处理方式 | HTTP 状态码 | 日志级别 |
|------|----------|-------------|----------|
| 输入校验失败（@Size 等） | `GlobalExceptionHandler.handleValidationException` | 400 | 无需记录 |
| 业务异常（BusinessException） | `GlobalExceptionHandler.handleBusinessException` | 异常码 | WARN |
| 未捕获异常 | `GlobalExceptionHandler.handleException` | 500 | ERROR（含堆栈） |
| JWT 验证失败 | `JwtInterceptor` 直接写响应 | 401 | WARN |
| 登录速率超限 | `RateLimitInterceptor` 直接写响应 | 429 | INFO |
| Redis 连接失败 | `StockServiceProdImpl` try-catch 降级 | 无（透明降级） | WARN |
| 分页参数非法（page/size < 1） | 抛出 `BusinessException(400, ...)` | 400 | 无需记录 |

### 前端错误处理策略

| 场景 | 处理方式 |
|------|----------|
| 搜索 API 失败 | 设置 `errorMsg = "搜索失败，请稍后重试"` |
| 搜索结果为空 | 显示 `"未找到与"{keyword}"相关的搜索结果"` |
| 收藏/历史同步失败 | 保留本地状态，向上抛出错误 |
| 登录后数据加载失败 | 不阻断登录流程，记录错误 |

---

## Testing Strategy

### 双轨测试方法

本功能采用单元测试 + 属性测试的双轨策略：

- **单元测试（Unit Tests）**：验证具体示例、边界情况和错误条件
- **属性测试（Property-Based Tests）**：验证适用于所有输入的普遍属性

两者互补，共同保证功能正确性。

### 后端测试（jqwik）

**属性测试库**：`net.jqwik:jqwik:1.8.2`（已在 pom.xml 中配置）

每个属性测试最少运行 **100 次**迭代（jqwik 默认值），通过 `@Property(tries = 100)` 显式配置。

每个测试用 注释标注对应的设计属性：

```java
// Feature: security-and-quality-improvements, Property 2: 超长输入字段被拒绝
@Property(tries = 100)
void oversizedUsernameIsRejected(@ForAll @StringLength(min = 51, max = 200) String longUsername) {
    // ...
}
```

**需要实现的属性测试**：

| 测试类 | 属性 | 对应 Property |
|--------|------|---------------|
| `CorsConfigPropertyTest` | CORS 多源解析正确性 | Property 1 |
| `InputValidationPropertyTest` | 超长输入字段被拒绝 | Property 2 |
| `RateLimitInterceptorPropertyTest` | 速率限制触发后拒绝请求 | Property 3 |
| `RateLimitInterceptorPropertyTest` | 登录成功清除速率限制计数 | Property 4 |
| `RateLimitInterceptorPropertyTest` | X-Forwarded-For 头优先 | Property 5 |
| `UserServicePropertyTest` | 事务回滚保证数据一致性 | Property 6 |
| `StockServiceProdPropertyTest` | 搜索结果包含关键词 | Property 7 |
| `PageResultPropertyTest` | 分页结果结构完整性 | Property 14 |
| `PageResultPropertyTest` | 分页 size 超限截断为 100 | Property 15 |
| `StockCachePropertyTest` | 缓存命中时不查询数据库 | Property 16 |
| `StockCachePropertyTest` | 缓存 miss 后写入 Redis 并设置 TTL | Property 17 |
| `StockCachePropertyTest` | Redis 不可用时降级查询数据库 | Property 18 |

**单元测试（示例和边界情况）**：

- `CorsConfigTest`：默认值 `http://localhost:5173`（Requirement 1.2）
- `InputValidationTest`：合法长度的字段通过校验
- `RateLimitTest`：第 1-4 次失败不触发限制
- `PaginationTest`：`page=0` 或 `size=0` 返回 400（Requirement 11.3）
- `SearchResultsViewTest`：空关键词不发起请求（Requirement 7.4）；空结果显示正确提示（Requirement 8.2）

### 前端测试（Vitest）

**属性测试库**：`@fast-check/vitest`（fast-check 的 Vitest 集成）

每个属性测试最少运行 **100 次**迭代，通过 `{ numRuns: 100 }` 配置。

标注格式：

```javascript
// Feature: security-and-quality-improvements, Property 8: 防抖仅触发一次搜索
it.prop([fc.array(fc.string(), { minLength: 2, maxLength: 10 })])(
  '防抖仅触发一次搜索',
  async (inputs) => { ... },
  { numRuns: 100 }
)
```

**需要实现的属性测试**：

| 测试文件 | 属性 | 对应 Property |
|----------|------|---------------|
| `SearchResultsView.test.js` | 防抖仅触发一次搜索 | Property 8 |
| `SearchResultsView.test.js` | 搜索错误时显示错误提示 | Property 9 |
| `SearchResultsView.test.js` | 加载状态与错误提示互斥 | Property 10 |
| `user.test.js` | 收藏操作同步后端 | Property 11 |
| `user.test.js` | 登录后同步收藏与历史 | Property 12 |
| `user.test.js` | 后端同步失败保留本地状态 | Property 13 |

**单元测试（示例和边界情况）**：

- `SearchResultsView.test.js`：空关键词不发起请求（Requirement 7.4）；空结果显示正确提示（Requirement 8.2）
- `auth.test.js`：新增 API 方法（addFavorite、removeFavorite、getFavorites、getHistory）的请求格式验证
