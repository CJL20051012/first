# 技术设计文档 — 登录页、智能对比页、搜索结果页与 Spring Boot 后端

## 概述

本设计文档描述财报智能解读助手的四大功能扩展模块的技术实现方案。在现有 Vue 3 + Vite + Pinia + Vue Router + Element Plus + ECharts 前端架构基础上，新增登录页（含几何角色动画）、智能对比页（双公司财务指标对比与雷达图）、搜索结果页（网格卡片布局），并构建 Spring Boot 后端服务提供完整的 RESTful API，替代现有 Mock 数据层。

### 设计目标

- 渐进式迁移：新增页面与后端 API 模块，不破坏现有 Mock 驱动的页面功能
- 前后端分离：前端通过 Axios APIClient 调用后端 RESTful API，JWT 令牌认证
- 独立布局支持：登录页采用独立布局（无 AppHeader/AppFooter），其他新页面复用现有布局
- 后端分层架构：Controller → Service → Mapper 三层分离，MyBatis-Plus ORM

## 架构

### 整体架构更新

```mermaid
graph TB
    subgraph 前端 - 视图层
        HomeView[首页 HomeView]
        DetailView[财报详情页 DetailView]
        UserCenterView[用户中心页 UserCenterView]
        LoginView[登录页 LoginView ★新增]
        CompareView[智能对比页 CompareView ★新增]
        SearchResultsView[搜索结果页 SearchResultsView ★新增]
    end

    subgraph 前端 - 组件层
        AppHeader[导航栏 AppHeader]
        AppFooter[底部 AppFooter]
        StockCard[股票卡片 StockCard]
        ChartWrapper[图表封装 ChartWrapper]
        AIPanel[AI解读面板 AIPanel]
        GeometricCharacter[几何角色 ★新增]
    end

    subgraph 前端 - 状态层
        UserStore[UserStore 扩展token]
        StockStore[StockStore]
        CompareStore[CompareStore ★新增]
    end

    subgraph 前端 - API层
        APIClient[Axios APIClient]
        AuthAPI[AuthAPI ★新增]
        CompareAPI[CompareAPI ★新增]
        StockAPI[StockAPI]
        UserAPI[UserAPI]
    end

    subgraph Spring Boot 后端
        UserController[UserController]
        StockController[StockController]
        AIController[AIController]
        CompareController[CompareController]
        ServiceLayer[Service 层]
        MapperLayer[Mapper 层]
        MySQL[(MySQL)]
        Redis[(Redis)]
    end

    前端 - 视图层 --> 前端 - 组件层
    前端 - 视图层 --> 前端 - 状态层
    前端 - 状态层 --> 前端 - API层
    前端 - API层 -->|HTTP/JWT| Spring Boot 后端
    ServiceLayer --> MapperLayer
    MapperLayer --> MySQL
    ServiceLayer --> Redis
```

### 路由架构更新

```mermaid
graph LR
    Router[Vue Router] --> Home["/ → HomeView"]
    Router --> Detail["/stock/:code → DetailView"]
    Router --> User["/user → UserCenterView"]
    Router --> Login["/login → LoginView ★新增"]
    Router --> Compare["/compare → CompareView ★新增"]
    Router --> Search["/search?q=xxx → SearchResultsView ★新增"]

    Login -->|独立布局| NoHeader[无 AppHeader/AppFooter]
    User -->|未登录| LoginGuard{路由守卫}
    LoginGuard -->|重定向| Login
    Login -->|已登录| HomeGuard{路由守卫}
    HomeGuard -->|重定向| Home
```

### App.vue 布局更新

当前 App.vue 对所有路由统一使用 AppHeader + AppFooter 布局。需要更新为条件布局，登录页不显示 Header/Footer：

```vue
<template>
  <div id="layout">
    <template v-if="!isLoginPage">
      <AppHeader />
    </template>
    <main class="app-main">
      <router-view />
    </main>
    <template v-if="!isLoginPage">
      <AppFooter />
    </template>
  </div>
</template>
```

通过 `useRoute()` 判断当前路由 name 是否为 `'Login'` 来控制布局。

### 后端架构

```mermaid
graph TB
    subgraph Spring Boot 3.2.5
        subgraph Controller层
            UC[UserController]
            SC[StockController]
            AC[AIController]
            CC[CompareController]
        end
        subgraph Service层
            US[UserService]
            SS[StockService]
            AS[AIService]
            CS[CompareService]
        end
        subgraph Mapper层
            UM[UserMapper]
            FM[FavoriteMapper]
            SHM[SearchHistoryMapper]
            SBM[StockBasicMapper]
        end
        subgraph 配置层
            CORS[CorsConfig]
            JWT[JwtInterceptor]
            GEH[GlobalExceptionHandler]
            K4J[Knife4jConfig]
        end
        subgraph 通用层
            Result[Result 统一响应]
            JwtUtil[JwtUtil 工具类]
        end
    end

    Controller层 --> Service层
    Service层 --> Mapper层
    Mapper层 --> DB[(MySQL)]
    Service层 --> RD[(Redis)]
    JWT --> JwtUtil
```

后端包结构：

```
com.financial.assistant/
├── controller/        # REST 控制器
├── service/           # 业务逻辑层
│   └── impl/          # Service 实现类
├── mapper/            # MyBatis-Plus Mapper 接口
├── entity/            # 实体类（对应数据库表）
├── dto/               # 数据传输对象（请求/响应）
├── config/            # 配置类（CORS、Knife4j、Redis）
├── interceptor/       # JWT 认证拦截器
├── common/            # 通用类（Result、错误码枚举）
└── util/              # 工具类（JwtUtil、BCrypt 封装）
```

## 组件与接口

### 1. 路由配置更新 (`src/router/index.js`)

新增路由：

```javascript
const routes = [
  // 现有路由
  { path: '/', name: 'Home', component: () => import('@/views/HomeView.vue') },
  { path: '/stock/:code', name: 'Detail', component: () => import('@/views/DetailView.vue') },
  { path: '/user', name: 'User', component: () => import('@/views/UserCenterView.vue'), meta: { requiresAuth: true } },
  // ★ 新增路由
  { path: '/login', name: 'Login', component: () => import('@/views/LoginView.vue'), meta: { layout: 'blank' } },
  { path: '/compare', name: 'Compare', component: () => import('@/views/CompareView.vue') },
  { path: '/search', name: 'Search', component: () => import('@/views/SearchResultsView.vue') }
]
```

路由守卫更新：
- 未登录用户访问 `requiresAuth` 页面 → 重定向到 `/login`（原来重定向到 `/`）
- 已登录用户访问 `/login` → 重定向到 `/`

### 2. 新增状态管理

#### CompareStore (`src/stores/compare.js`) ★新增

```javascript
// State
{
  companyA: { name: '贵州茅台', code: '600519' },
  companyB: { name: '五粮液', code: '000858' },
  companyAData: null,       // 左侧公司财务指标数据
  companyBData: null,       // 右侧公司财务指标数据
  radarData: null,          // 雷达图五维度评分数据
  aiAnalysis: '',           // AI 对比分析文本
  loading: false
}

// Actions
fetchCompareData()          // 获取两家公司对比数据（指标 + 雷达图 + AI 分析）
swapCompanies()             // 交换 companyA 和 companyB
setCompanyA(company)        // 设置左侧公司
setCompanyB(company)        // 设置右侧公司
```

#### UserStore 扩展 (`src/stores/user.js`)

新增 state：
```javascript
{
  // 现有字段...
  token: localStorage.getItem('token') || null  // JWT 令牌
}
```

新增/修改 actions：
```javascript
// 修改 login：调用 AuthAPI，存储 JWT
async login(username, password) {
  const { token } = await AuthAPI.login(username, password)
  this.token = token
  localStorage.setItem('token', token)
  this.isLoggedIn = true
  const userInfo = await AuthAPI.getUserInfo()
  this.userInfo = userInfo
}

// 修改 logout：清除 JWT
logout() {
  this.token = null
  localStorage.removeItem('token')
  this.isLoggedIn = false
  this.userInfo = null
}
```

### 3. 新增 API 模块

#### AuthAPI (`src/api/auth.js`) ★新增

```javascript
import apiClient from './client.js'

export function login(username, password) {
  return apiClient.post('/user/login', { username, password })
  // → { code: 200, data: { token: 'xxx' } }
}

export function register(username, password) {
  return apiClient.post('/user/register', { username, password })
}

export function getUserInfo() {
  return apiClient.get('/user/info')
  // → { code: 200, data: { id, username, nickname, avatar, createTime } }
}
```

#### CompareAPI (`src/api/compare.js`) ★新增

```javascript
import apiClient from './client.js'

export function getCompareData(codeA, codeB) {
  return apiClient.post('/compare/analyze', { codeA, codeB })
  // → { companyAData: {...}, companyBData: {...} }
}

export function getRadarData(codeA, codeB) {
  return apiClient.post('/compare/radar', { codeA, codeB })
  // → { dimensions: [...], companyA: [...], companyB: [...] }
}

export function getAICompareAnalysis(codeA, codeB) {
  return apiClient.post('/compare/ai-analysis', { codeA, codeB })
  // → { analysis: '...' }
}
```

### 4. 新增视图组件

#### LoginView (`src/views/LoginView.vue`) ★新增

布局结构：
- 左侧区域（约 55% 宽度）：渐变背景 #F5F7FA → #E5E7EB，4 个 GeometricCharacter
- 右侧区域（约 45% 宽度）：白色背景，垂直居中 400px 宽登录卡片

登录卡片内部：
- 标题："欢迎回来" + 副标题
- Tab 切换："登录" / "注册"
- 账号输入框（用户图标前缀，高度 48px，圆角 12px）
- 密码输入框（锁图标前缀，眼睛图标切换明文/密文）
- "记住我30天"复选框（仅登录 Tab）
- 登录/注册按钮（#2D6AFF，圆角 40px）
- 底部切换链接

Props：无（独立页面）

内部状态：
```javascript
const activeTab = ref('login')     // 'login' | 'register'
const username = ref('')
const password = ref('')
const showPassword = ref(false)
const rememberMe = ref(false)
const errorMessage = ref('')
const loading = ref(false)
```

#### CompareView (`src/views/CompareView.vue`) ★新增

布局结构：
- 顶部：复用 AppHeader
- 公司选择区：两个 el-select（可搜索）+ 中间 ⇄ 交换按钮
- 指标卡片区：左右两列，每列 6 项指标（营业收入、净利润、ROE、资产负债率、营收增长率、净利润增长率）
- 雷达图区：ChartWrapper 组件，五维度（盈利能力、偿债能力、运营能力、成长能力、现金流），公司 A 蓝色 #2D6AFF，公司 B 橙色 #FF8C42
- AI 分析区：分析文本 + "重新生成"按钮

内部使用 CompareStore 管理数据。

#### SearchResultsView (`src/views/SearchResultsView.vue`) ★新增

布局结构：
- 顶部：复用 AppHeader，搜索框预填 route.query.q
- 结果标题："搜索结果：共 N 条"
- 结果网格：2 列布局，24px 间距，卡片圆角 16px
- 每张卡片：公司名称、股票代码、涨跌幅、"查看详情"按钮
- 空状态：无结果提示

数据来源：`route.query.q` → 调用 StockAPI 搜索或 Mock 过滤。

### 5. 新增子组件

#### GeometricCharacter (`src/components/GeometricCharacter.vue`) ★新增

| Prop | 类型 | 说明 |
|------|------|------|
| shape | string | 形态：'purple-rect' / 'black-rect' / 'orange-semi' / 'yellow-round' |

纯 CSS 绘制几何形态，包含两个圆形"眼睛"元素和一个"嘴巴"元素。代码中以注释标注动画交互的实现位置（眼睛跟随、打字状态、遮眼动作、confetti、沮丧表情）。

### 6. 后端 Controller 接口

#### UserController

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| POST | /api/user/register | { username, password } | Result\<void\> |
| POST | /api/user/login | { username, password } | Result\<{ token }\> |
| GET | /api/user/info | JWT Header | Result\<UserVO\> |
| POST | /api/user/favorite | { stockCode, stockName } | Result\<void\> |
| DELETE | /api/user/favorite/{stockCode} | JWT Header | Result\<void\> |
| GET | /api/user/favorites | JWT Header | Result\<List\<FavoriteVO\>\> |
| GET | /api/user/history | JWT Header | Result\<List\<HistoryVO\>\> |

#### StockController

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| GET | /api/stock/list | — | Result\<List\<StockBasicVO\>\> |
| GET | /api/stock/detail/{code} | code 路径参数 | Result\<StockDetailVO\> |
| GET | /api/stock/financial/{code} | code 路径参数, year 查询参数 | Result\<FinancialDataVO\> |
| GET | /api/stock/search | keyword 查询参数 | Result\<List\<StockBasicVO\>\> |

#### AIController

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| POST | /api/ai/interpret | { stockCode, year } | Result\<{ content }\> |

#### CompareController

| 方法 | 路径 | 参数 | 返回 |
|------|------|------|------|
| POST | /api/compare/analyze | { codeA, codeB } | Result\<CompareDataVO\> |
| POST | /api/compare/radar | { codeA, codeB } | Result\<RadarDataVO\> |
| POST | /api/compare/ai-analysis | { codeA, codeB } | Result\<{ analysis }\> |



## 数据模型

### 前端数据模型

#### CompareCompany（对比公司选项）

```typescript
interface CompareCompany {
  name: string    // 公司名称，如 "贵州茅台"
  code: string    // 股票代码，如 "600519"
}
```

#### CompanyFinancialMetrics（公司财务指标卡片数据）

```typescript
interface CompanyFinancialMetrics {
  revenue: number          // 营业收入（亿元）
  netProfit: number        // 净利润（亿元）
  roe: number              // ROE（小数）
  debtRatio: number        // 资产负债率（小数）
  yoyRevenue: number       // 营收增长率（小数）
  yoyNetProfit: number     // 净利润增长率（小数）
}
```

#### RadarData（雷达图数据）

```typescript
interface RadarData {
  dimensions: string[]     // 五维度名称：['盈利能力', '偿债能力', '运营能力', '成长能力', '现金流']
  companyA: number[]       // 公司 A 各维度评分（0-100）
  companyB: number[]       // 公司 B 各维度评分（0-100）
}
```

#### AuthToken（认证令牌）

```typescript
interface AuthToken {
  token: string            // JWT 令牌字符串
}
```

#### LoginForm（登录表单）

```typescript
interface LoginForm {
  username: string         // 用户名
  password: string         // 密码
}
```

#### SearchResultItem（搜索结果项）

```typescript
interface SearchResultItem {
  name: string             // 公司名称
  code: string             // 股票代码
  industry: string         // 行业
  change: number           // 涨跌幅
}
```

### 后端实体类

#### User（用户表）

```java
@TableName("t_user")
public class User {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String username;        // 用户名（唯一）
    private String password;        // BCrypt 加密密码
    private String nickname;        // 昵称
    private String avatar;          // 头像 URL
    private LocalDateTime createTime;
    private LocalDateTime updateTime;
}
```

#### Favorite（收藏表）

```java
@TableName("t_favorite")
public class Favorite {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;            // 用户 ID
    private String stockCode;       // 股票代码
    private String stockName;       // 公司名称
    private LocalDateTime createTime;
}
```

#### SearchHistory（搜索历史表）

```java
@TableName("t_search_history")
public class SearchHistory {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long userId;            // 用户 ID
    private String keyword;         // 搜索关键词
    private String stockCode;       // 股票代码
    private String stockName;       // 公司名称
    private LocalDateTime createTime;
}
```

#### StockBasic（股票基本信息表）

```java
@TableName("t_stock_basic")
public class StockBasic {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String code;            // 股票代码
    private String name;            // 公司名称
    private String industry;        // 行业
    private String listingDate;     // 上市日期
    private String marketCap;       // 总市值
}
```

### 后端统一响应格式

```java
public class Result<T> {
    private int code;               // 状态码：200 成功
    private String message;         // 提示信息
    private T data;                 // 响应数据

    public static <T> Result<T> success(T data) {
        return new Result<>(200, "success", data);
    }

    public static <T> Result<T> error(int code, String message) {
        return new Result<>(code, message, null);
    }
}
```

### 后端 DTO/VO

#### LoginRequest

```java
public class LoginRequest {
    @NotBlank(message = "用户名不能为空")
    private String username;
    @NotBlank(message = "密码不能为空")
    private String password;
}
```

#### CompareRequest

```java
public class CompareRequest {
    @NotBlank private String codeA;
    @NotBlank private String codeB;
}
```

#### CompareDataVO

```java
public class CompareDataVO {
    private CompanyFinancialMetrics companyAData;
    private CompanyFinancialMetrics companyBData;
}
```

#### RadarDataVO

```java
public class RadarDataVO {
    private List<String> dimensions;
    private List<Double> companyA;
    private List<Double> companyB;
}
```

### Mock 对比数据（前端 CompareAPI）

```javascript
// 贵州茅台 vs 五粮液 Mock 对比数据
const mockCompareData = {
  companyAData: {
    revenue: 1505, netProfit: 747, roe: 0.312,
    debtRatio: 0.228, yoyRevenue: 0.180, yoyNetProfit: 0.191
  },
  companyBData: {
    revenue: 832, netProfit: 302, roe: 0.245,
    debtRatio: 0.312, yoyRevenue: 0.125, yoyNetProfit: 0.138
  }
}

const mockRadarData = {
  dimensions: ['盈利能力', '偿债能力', '运营能力', '成长能力', '现金流'],
  companyA: [95, 88, 82, 85, 90],
  companyB: [78, 72, 75, 70, 68]
}

const mockAICompareAnalysis = `贵州茅台与五粮液同为白酒行业龙头...`
```

### 后端 application.yml 关键配置

```yaml
server:
  port: 8080

spring:
  datasource:
    url: jdbc:mysql://localhost:3306/financial_assistant?useSSL=false&serverTimezone=Asia/Shanghai
    username: root
    password: ${DB_PASSWORD}
    driver-class-name: com.mysql.cj.jdbc.Driver
  data:
    redis:
      host: localhost
      port: 6379

mybatis-plus:
  mapper-locations: classpath:mapper/*.xml
  configuration:
    map-underscore-to-camel-case: true

jwt:
  secret: ${JWT_SECRET}
  expiration: 86400000  # 24小时

knife4j:
  enable: true
```



## 正确性属性

*属性（Property）是指在系统所有有效执行中都应成立的特征或行为——本质上是对系统应做什么的形式化陈述。属性是人类可读规范与机器可验证正确性保证之间的桥梁。*

### 属性 1：路由守卫认证正确性

*对于任意* 登录状态（isLoggedIn 为 true 或 false）和任意目标路由，当用户未登录时访问 `requiresAuth` 页面（如 `/user`）应被重定向到 `/login`；当用户已登录时访问 `/login` 应被重定向到 `/`。

**验证需求：4.3, 4.4**

### 属性 2：登录表单空值校验

*对于任意* 由纯空白字符组成的字符串（包括空字符串、空格、制表符等）作为用户名或密码，提交登录表单时应被拒绝，表单不应发起 API 请求，且应显示校验错误信息。

**验证需求：2.6**

### 属性 3：密码可见性切换

*对于任意* 初始密码可见性状态（明文或密文），点击眼睛图标按钮一次应翻转可见性状态，再点击一次应恢复到初始状态。

**验证需求：2.3**

### 属性 4：登录/登出令牌 round-trip

*对于任意* 有效的用户名和密码，登录成功后 UserStore.token 应非空且与 localStorage 中存储的 token 一致，UserStore.isLoggedIn 应为 true；随后执行登出操作后，UserStore.token 应为 null，localStorage 中不应存在 token，UserStore.isLoggedIn 应为 false。

**验证需求：2.8, 20.3, 20.4**

### 属性 5：GeometricCharacter 结构完整性

*对于任意* 有效的 shape 类型（'purple-rect'、'black-rect'、'orange-semi'、'yellow-round'），渲染后的 GeometricCharacter 组件应包含恰好 2 个"眼睛"元素和 1 个"嘴巴"元素。

**验证需求：3.2**

### 属性 6：CompareStore 交换 round-trip

*对于任意* 两个不同的公司对象 A 和 B，设置 companyA 为 A、companyB 为 B 后执行 swapCompanies，companyA 应等于 B 且 companyB 应等于 A；再次执行 swapCompanies 应恢复到原始状态。

**验证需求：5.4, 8.2**

### 属性 7：对比指标卡片完整性

*对于任意* 有效的 CompanyFinancialMetrics 对象，渲染后的指标卡片区域应包含全部六项指标的数值展示：营业收入、净利润、ROE、资产负债率、营收增长率、净利润增长率。

**验证需求：6.2**

### 属性 8：变化值箭头颜色规则

*对于任意* 数值型变化值，当值大于 0 时应显示红色向上箭头，当值小于 0 时应显示绿色向下箭头。

**验证需求：6.3**

### 属性 9：搜索结果计数一致性

*对于任意* 搜索结果数组，页面显示的"共 N 条"中的 N 应等于实际结果数组的长度。

**验证需求：10.2**

### 属性 10：搜索结果卡片信息完整性

*对于任意* SearchResultItem 对象（包含 name、code、change），渲染后的搜索结果卡片应包含公司名称、股票代码和涨跌幅信息。

**验证需求：10.3**

### 属性 11：搜索结果导航正确性

*对于任意* 非空股票代码，点击搜索结果卡片的"查看详情"按钮后，路由应导航到 `/stock/{该股票代码}` 路径。

**验证需求：10.4**

### 属性 12：后端注册/登录/获取用户信息 round-trip

*对于任意* 有效的用户名和密码，注册后使用相同凭证登录应返回有效 JWT 令牌，使用该令牌调用 getUserInfo 应返回与注册时相同的用户名。

**验证需求：14.1, 14.2, 14.3, 14.6**

### 属性 13：后端 JWT 令牌验证

*对于任意* 非法或过期的 JWT 字符串，携带该令牌访问受保护的 API 端点应返回 HTTP 401 状态码；不携带令牌访问受保护端点同样应返回 401。

**验证需求：14.4, 14.5**

### 属性 14：后端股票详情代码匹配

*对于任意* 数据库中存在的股票代码，调用 GET `/api/stock/detail/{code}` 返回的数据中 code 字段应与请求的代码一致。

**验证需求：15.2**

### 属性 15：后端财务数据年份匹配

*对于任意* 有效的股票代码和年份组合，调用 GET `/api/stock/financial/{code}?year={year}` 返回的数据中 year 字段应与请求的年份一致。

**验证需求：15.3**

### 属性 16：后端股票搜索相关性

*对于任意* 搜索关键词，调用 GET `/api/stock/search?keyword={keyword}` 返回的每条结果的 name 或 code 字段应包含该关键词（不区分大小写）。

**验证需求：15.4**

### 属性 17：后端对比分析数据完整性

*对于任意* 两个有效的股票代码，调用 POST `/api/compare/analyze` 返回的数据应同时包含 companyAData 和 companyBData，且每个对象应包含全部六项财务指标字段。

**验证需求：17.1**

### 属性 18：后端雷达图数据维度一致性

*对于任意* 两个有效的股票代码，调用 POST `/api/compare/radar` 返回的 dimensions 数组长度应为 5，companyA 和 companyB 评分数组长度也应为 5，且所有评分值应在 0-100 范围内。

**验证需求：17.2**

### 属性 19：后端统一响应格式一致性

*对于任意* 后端 API 调用（无论成功或失败），响应 JSON 应包含 code、message 和 data 三个字段；成功时 code 为 200 且 message 为 "success"；失败时 code 为对应错误码且 message 为具体错误描述。

**验证需求：18.2, 21.1, 21.2, 21.3**

### 属性 20：后端收藏增删 round-trip

*对于任意* 已认证用户和有效的股票信息，添加收藏后查询收藏列表应包含该股票；随后删除该收藏后查询收藏列表应不再包含该股票。

**验证需求：19.1, 19.2, 19.3**

### 属性 21：后端搜索自动记录历史

*对于任意* 已认证用户和搜索关键词，执行搜索操作后查询搜索历史应包含该关键词的记录。

**验证需求：19.5**

### 属性 22：APIClient 令牌注入

*对于任意* UserStore 中存储的非空 token 值，通过 APIClient 发出的请求的 Authorization 请求头应为 `Bearer {token}`。

**验证需求：20.5**

## 错误处理

### 前端错误处理

#### 登录页错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 表单校验失败（空用户名/密码） | 在表单下方显示红色校验错误提示文字，不发起 API 请求 |
| 登录凭证错误（401） | 显示"用户名或密码错误"提示，清空密码输入框 |
| 注册用户名已存在（409） | 显示"该用户名已被注册"提示 |
| 网络请求失败 | 显示"网络连接失败，请稍后重试"提示 |
| JWT 令牌过期 | APIClient 响应拦截器检测 401，清除 token 并重定向到 `/login` |

#### 对比页错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 对比数据加载失败 | 显示"数据加载失败"提示，提供重试按钮 |
| 选择相同公司对比 | 前端校验阻止，提示"请选择不同的公司进行对比" |
| AI 分析生成失败 | AI 分析区域显示"分析生成失败"，保留重新生成按钮 |
| 雷达图渲染失败 | ChartWrapper 内部 try-catch，显示"图表加载失败"占位 |

#### 搜索结果页错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 搜索关键词为空 | 显示"请输入搜索关键词"提示 |
| 搜索无结果 | 显示空状态插图和"未找到匹配结果"文字 |
| 搜索请求失败 | 显示"搜索失败，请稍后重试"提示 |
| 路由 query 参数 q 缺失 | 显示搜索框，提示用户输入关键词 |

### 后端错误处理

#### 全局异常处理器 (`GlobalExceptionHandler`)

| 异常类型 | HTTP 状态码 | 错误码 | 处理方式 |
|----------|------------|--------|----------|
| MethodArgumentNotValidException | 400 | 400 | 提取字段校验错误信息，返回具体校验失败描述 |
| HttpMessageNotReadableException | 400 | 400 | 返回"请求参数格式错误" |
| NoHandlerFoundException | 404 | 404 | 返回"资源不存在" |
| 自定义 BusinessException | 对应状态码 | 自定义 | 返回业务错误描述 |
| Exception（兜底） | 500 | 500 | 记录日志，返回"服务器内部错误" |

#### JWT 认证拦截器错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 请求头无 Authorization | 返回 401，message: "未提供认证令牌" |
| JWT 格式无效 | 返回 401，message: "令牌格式无效" |
| JWT 已过期 | 返回 401，message: "令牌已过期，请重新登录" |
| JWT 签名验证失败 | 返回 401，message: "令牌验证失败" |

#### 业务层错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 注册用户名已存在 | 抛出 BusinessException(409, "该用户名已被注册") |
| 登录密码错误 | 抛出 BusinessException(401, "用户名或密码错误") |
| 股票代码不存在 | 抛出 BusinessException(404, "未找到该股票信息") |
| 重复收藏 | 静默忽略，不抛出异常（幂等操作） |

## 测试策略

### 测试框架选择

**前端：**
- 单元测试框架：Vitest（与 Vite 原生集成）
- 组件测试：@vue/test-utils + Vitest
- 属性测试库：fast-check（已在 devDependencies 中）
- 测试运行：`vitest --run`

**后端：**
- 单元测试框架：JUnit 5 + Mockito
- 集成测试：Spring Boot Test + H2 内存数据库
- 属性测试库：jqwik（Java 属性测试库）
- API 测试：MockMvc

### 单元测试

单元测试聚焦于具体示例、边界情况和错误条件：

**前端单元测试：**

1. **LoginView 测试** (`src/views/__tests__/LoginView.test.js`)
   - 渲染登录/注册 Tab 切换
   - 空表单提交显示错误
   - 密码可见性切换
   - 登录成功后路由跳转
   - 已登录用户访问 /login 重定向

2. **CompareView 测试** (`src/views/__tests__/CompareView.test.js`)
   - 默认选中贵州茅台和五粮液
   - 交换按钮功能
   - 指标卡片渲染
   - 雷达图配置正确性

3. **SearchResultsView 测试** (`src/views/__tests__/SearchResultsView.test.js`)
   - 搜索关键词预填
   - 结果卡片渲染
   - 空结果状态展示
   - 查看详情导航

4. **GeometricCharacter 测试** (`src/components/__tests__/GeometricCharacter.test.js`)
   - 四种形态渲染
   - 眼睛和嘴巴元素存在

5. **CompareStore 测试** (`src/stores/__tests__/compare.test.js`)
   - 初始状态
   - setCompanyA/setCompanyB
   - swapCompanies
   - fetchCompareData

6. **UserStore 扩展测试** (`src/stores/__tests__/user.test.js`)
   - token 状态管理
   - login 存储 JWT
   - logout 清除 JWT

7. **AuthAPI 测试** (`src/api/__tests__/auth.test.js`)
   - login/register/getUserInfo 接口调用

8. **CompareAPI 测试** (`src/api/__tests__/compare.test.js`)
   - getCompareData/getRadarData/getAICompareAnalysis 接口调用

9. **路由守卫测试** (`src/router/__tests__/index.test.js`)
   - 未登录访问 /user 重定向到 /login
   - 已登录访问 /login 重定向到 /
   - 新路由映射正确性

**后端单元测试：**

1. **UserController 测试**
   - 注册成功/用户名已存在
   - 登录成功/密码错误
   - 获取用户信息

2. **StockController 测试**
   - 股票列表/详情/财务数据/搜索

3. **CompareController 测试**
   - 对比分析/雷达图/AI 分析

4. **JwtUtil 测试**
   - 生成/解析/验证过期令牌

5. **GlobalExceptionHandler 测试**
   - 各类异常的统一响应格式

### 属性测试

属性测试使用 fast-check（前端）和 jqwik（后端）验证通用属性，每个测试至少运行 100 次迭代。每个属性测试必须通过注释引用设计文档中的属性编号。

**前端属性测试：**

1. **Feature: login-compare-search-backend, Property 1: 路由守卫认证正确性**
   - 生成随机登录状态，验证路由守卫对 /user 和 /login 的重定向行为

2. **Feature: login-compare-search-backend, Property 2: 登录表单空值校验**
   - 生成随机纯空白字符串，验证表单拒绝提交

3. **Feature: login-compare-search-backend, Property 3: 密码可见性切换**
   - 生成随机初始可见性状态，验证双击切换恢复原状态

4. **Feature: login-compare-search-backend, Property 4: 登录/登出令牌 round-trip**
   - 生成随机 token 字符串，验证 login 存储后 logout 清除的一致性

5. **Feature: login-compare-search-backend, Property 5: GeometricCharacter 结构完整性**
   - 遍历所有 shape 类型，验证眼睛和嘴巴元素数量

6. **Feature: login-compare-search-backend, Property 6: CompareStore 交换 round-trip**
   - 生成随机公司对象对，验证双次 swap 恢复原状态

7. **Feature: login-compare-search-backend, Property 7: 对比指标卡片完整性**
   - 生成随机 CompanyFinancialMetrics，验证六项指标均被渲染

8. **Feature: login-compare-search-backend, Property 8: 变化值箭头颜色规则**
   - 生成随机正数和负数，验证箭头方向和颜色

9. **Feature: login-compare-search-backend, Property 9: 搜索结果计数一致性**
   - 生成随机长度的搜索结果数组，验证显示计数与数组长度一致

10. **Feature: login-compare-search-backend, Property 10: 搜索结果卡片信息完整性**
    - 生成随机 SearchResultItem，验证卡片包含 name、code、change

11. **Feature: login-compare-search-backend, Property 11: 搜索结果导航正确性**
    - 生成随机非空股票代码，验证点击后路由路径正确

12. **Feature: login-compare-search-backend, Property 22: APIClient 令牌注入**
    - 生成随机 token 字符串，验证请求头 Authorization 格式正确

**后端属性测试：**

13. **Feature: login-compare-search-backend, Property 12: 后端注册/登录/获取用户信息 round-trip**
    - 生成随机用户名和密码，验证注册→登录→获取信息的完整流程

14. **Feature: login-compare-search-backend, Property 13: 后端 JWT 令牌验证**
    - 生成随机非法字符串作为 JWT，验证均返回 401

15. **Feature: login-compare-search-backend, Property 14: 后端股票详情代码匹配**
    - 对所有已知股票代码，验证返回数据的 code 字段匹配

16. **Feature: login-compare-search-backend, Property 15: 后端财务数据年份匹配**
    - 对所有有效代码和年份组合，验证返回数据的 year 字段匹配

17. **Feature: login-compare-search-backend, Property 16: 后端股票搜索相关性**
    - 生成随机关键词子串，验证所有返回结果包含该关键词

18. **Feature: login-compare-search-backend, Property 17: 后端对比分析数据完整性**
    - 对所有有效股票代码对，验证返回数据包含双方六项指标

19. **Feature: login-compare-search-backend, Property 18: 后端雷达图数据维度一致性**
    - 对所有有效股票代码对，验证 dimensions 长度为 5，评分在 0-100

20. **Feature: login-compare-search-backend, Property 19: 后端统一响应格式一致性**
    - 对所有 API 端点的成功和失败场景，验证响应包含 code/message/data

21. **Feature: login-compare-search-backend, Property 20: 后端收藏增删 round-trip**
    - 生成随机股票信息，验证添加→查询包含→删除→查询不包含

22. **Feature: login-compare-search-backend, Property 21: 后端搜索自动记录历史**
    - 生成随机关键词，验证搜索后历史记录包含该关键词

### 测试配置

前端属性测试配置示例：

```javascript
import fc from 'fast-check'

// Feature: login-compare-search-backend, Property 6: CompareStore 交换 round-trip
fc.assert(
  fc.property(
    fc.record({ name: fc.string({ minLength: 1 }), code: fc.string({ minLength: 1 }) }),
    fc.record({ name: fc.string({ minLength: 1 }), code: fc.string({ minLength: 1 }) }),
    (companyA, companyB) => {
      store.setCompanyA(companyA)
      store.setCompanyB(companyB)
      store.swapCompanies()
      store.swapCompanies()
      return store.companyA.code === companyA.code && store.companyB.code === companyB.code
    }
  ),
  { numRuns: 100 }
)
```

后端属性测试配置示例（jqwik）：

```java
@Property(tries = 100)
// Feature: login-compare-search-backend, Property 13: 后端 JWT 令牌验证
void invalidJwtShouldReturn401(@ForAll @StringLength(min = 1, max = 200) String fakeToken) {
    mockMvc.perform(get("/api/user/info")
            .header("Authorization", "Bearer " + fakeToken))
            .andExpect(status().isUnauthorized());
}
```
