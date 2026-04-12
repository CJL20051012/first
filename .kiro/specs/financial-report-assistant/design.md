# 技术设计文档 — 财报智能解读助手

## 概述

财报智能解读助手是一个基于 Vue 3 生态的前端单页应用（SPA），为用户提供股票财报数据展示、趋势图表可视化和 AI 智能解读功能。系统采用 Vite 构建、Pinia 状态管理、Vue Router 路由、Element Plus UI 组件库和 ECharts 图表库，所有后端数据通过 Mock 模拟实现。

### 设计目标

- 模块化架构：各功能模块职责清晰，便于维护和扩展
- Mock 驱动开发：API 层与 Mock 数据解耦，未来可无缝切换真实后端
- 响应式体验：支持桌面端和移动端自适应布局
- 组合式 API：充分利用 Vue 3 Composition API 提升代码复用性

## 架构

### 整体架构

系统采用经典的前端分层架构：

```mermaid
graph TB
    subgraph 视图层
        HomeView[首页 HomeView]
        DetailView[财报详情页 DetailView]
        UserCenterView[用户中心页 UserCenterView]
    end

    subgraph 组件层
        AppHeader[导航栏 AppHeader]
        AppFooter[底部 AppFooter]
        StockCard[股票卡片 StockCard]
        ChartWrapper[图表封装 ChartWrapper]
        AIPanel[AI解读面板 AIPanel]
    end

    subgraph 逻辑层
        useStockData[useStockData 组合式函数]
        useAI[useAI 组合式函数]
        Utils[工具函数 formatNumber/formatPercent/formatDate]
    end

    subgraph 状态层
        UserStore[UserStore]
        StockStore[StockStore]
    end

    subgraph 数据层
        APIClient[Axios 封装 APIClient]
        StockAPI[StockAPI Mock]
        UserAPI[UserAPI Mock]
        MockData[Mock 数据]
    end

    视图层 --> 组件层
    视图层 --> 逻辑层
    组件层 --> 逻辑层
    逻辑层 --> 状态层
    逻辑层 --> 数据层
    状态层 --> 数据层
    StockAPI --> MockData
    UserAPI --> MockData
```

### 路由架构

```mermaid
graph LR
    Router[Vue Router] --> Home["/ → HomeView"]
    Router --> Detail["/stock/:code → DetailView"]
    Router --> User["/user → UserCenterView"]
    User -->|未登录| Guard{路由守卫}
    Guard -->|重定向| Home
```

### 数据流

```mermaid
sequenceDiagram
    participant V as 视图/组件
    participant C as 组合式函数
    participant S as Pinia Store
    participant A as API 层
    participant M as Mock 数据

    V->>C: 调用 fetchData()
    C->>A: 发起 API 请求
    A->>M: 返回 Mock 数据
    A-->>C: 响应数据
    C->>S: 更新 Store 状态
    S-->>V: 响应式更新视图
```

## 设计令牌（颜色系统）

```scss
// styles/index.scss CSS 变量
:root {
  --color-primary: #2D6AFF;       // 主色调（蓝色）
  --color-up: #E53935;            // 涨幅红色
  --color-down: #10B981;          // 跌幅/净利润绿色
  --color-bg: #F5F7FA;            // 背景灰
  --color-text-primary: #111111;  // 文字黑
  --color-text-secondary: #666666; // 文字灰（次要）
  --color-text-tertiary: #999999; // 文字灰（辅助）
  --color-border-light: #F0F0F0; // 边框浅
  --color-border: #E8E8E8;       // 边框中
  --color-border-dark: #DDDDDD;  // 边框深
}
```

## 组件与接口

### 1. 路由配置 (`src/router/index.js`)

```javascript
// 路由表
const routes = [
  { path: '/', name: 'Home', component: () => import('@/views/HomeView.vue') },
  { path: '/stock/:code', name: 'Detail', component: () => import('@/views/DetailView.vue') },
  { path: '/user', name: 'User', component: () => import('@/views/UserCenterView.vue'), meta: { requiresAuth: true } }
]

// scrollBehavior: () => ({ top: 0 })
// beforeEach 守卫：检查 meta.requiresAuth && !userStore.isLoggedIn → 重定向 '/'
```

### 2. 状态管理

#### UserStore (`src/stores/user.js`)

```javascript
// State
{
  isLoggedIn: false,        // boolean
  userInfo: null,           // { name: string, avatar: string, registerDate: string } | null
  favorites: [],            // Array<{ name: string, code: string }>
  history: []               // Array<{ name: string, code: string, time: string }>
}

// Actions
login()                     // 模拟登录，设置 isLoggedIn=true 和 userInfo
logout()                    // 清空登录状态和用户信息
addFavorite(stock)          // 添加股票到收藏列表（去重）
removeFavorite(code)        // 根据 code 从收藏列表移除
addHistory(record)          // 添加历史查询记录
```

#### StockStore (`src/stores/stock.js`)

```javascript
// State
{
  currentStock: null,       // { name: string, code: string, industry: string, change: number } | null
  financialData: null,      // FinancialData | null
  selectedYear: 2024,       // number
  selectedTab: 'profitability' // string
}

// Actions
fetchStockData(code)        // 调用 StockAPI 获取股票详情和财务数据
setYear(year)               // 设置选中年份
setTab(tab)                 // 设置选中标签页
```

### 3. API 层

#### APIClient (`src/api/client.js`)

```javascript
// 创建 Axios 实例
const apiClient = axios.create({
  baseURL: import.meta.env.VITE_API_BASE_URL
})

// 请求拦截器：添加 Authorization header
// 响应拦截器：统一错误处理，提取 response.data
```

#### StockAPI (`src/api/stock.js`)

```javascript
getStockList()                    // → Promise<Array<StockItem>>
getStockDetail(code: string)      // → Promise<StockDetail>
getFinancialData(code: string, year: number) // → Promise<FinancialData>
getAIInterpretation(code: string, year: number) // → Promise<string>
```

#### UserAPI (`src/api/user.js`)

```javascript
login(credentials)                // → Promise<UserInfo>
getFavorites()                    // → Promise<Array<FavoriteItem>>
addFavorite(stock)                // → Promise<void>
removeFavorite(code: string)      // → Promise<void>
getHistory()                      // → Promise<Array<HistoryItem>>
```

### 4. 组件接口

#### AppHeader (`src/components/AppHeader.vue`)

- 无 Props
- 内部使用 UserStore 读取登录状态
- 搜索提交 → `router.push('/stock/${code}')`
- 登录按钮 → `userStore.login()`
- 用户头像点击 → `router.push('/user')`

#### AppFooter (`src/components/AppFooter.vue`)

- 无 Props，纯展示组件
- 显示文字："数据来源：Tushare/东方财富"

#### StockCard (`src/components/StockCard.vue`)

| Prop | 类型 | 说明 |
|------|------|------|
| name | string | 公司名称 |
| code | string | 股票代码 |
| change | number | 涨跌幅 |

| Emit | 说明 |
|------|------|
| click | 卡片点击事件 |

- 显示趋势图标：change > 0 时 trending-up，change < 0 时 trending-down
- 涨幅红色 #E53935，跌幅绿色 #10B981

#### ChartWrapper (`src/components/ChartWrapper.vue`)

| Prop | 类型 | 默认值 | 说明 |
|------|------|--------|------|
| option | Object | — | ECharts 配置对象 |
| height | string | '400px' | 图表高度 |

- watch(option) → `chart.setOption(option)`
- window resize → `chart.resize()`
- onUnmounted → `chart.dispose()`

#### AIPanel (`src/components/AIPanel.vue`)

| Prop | 类型 | 说明 |
|------|------|------|
| content | string | AI 解读文本 |
| loading | boolean | 加载状态 |

| Emit | 说明 |
|------|------|
| regenerate | 重新生成事件 |

- 标题区域：机器人图标（bot icon）+ 标题文字"AI 智能解读"
- 提示文字："当前查看：{年份}年 {标签页名称}"（蓝色）
- 解读文本行高 1.7
- 底部右对齐"重新生成"按钮（带 refresh-cw 图标）

### 5. 组合式函数

#### useStockData (`src/composables/useStockData.js`)

```javascript
function useStockData() {
  const stockInfo = ref(null)
  const financialData = ref(null)
  const loading = ref(false)

  async function fetchData(code) { /* 调用 StockAPI */ }

  return { stockInfo, financialData, loading, fetchData }
}
```

#### useAI (`src/composables/useAI.js`)

```javascript
function useAI() {
  const aiContent = ref('')
  const aiLoading = ref(false)

  async function fetchAI(code, year) { /* 调用 StockAPI.getAIInterpretation */ }

  return { aiContent, aiLoading, fetchAI }
}
```

### 6. 工具函数 (`src/utils/format.js`)

```javascript
formatNumber(num: number): string    // 1234567 → "1,234,567"
formatPercent(val: number): string   // 0.312 → "31.2%"
formatDate(dateStr: string): string  // 使用 dayjs 格式化为 "YYYY-MM-DD"
```

### 7. 视图组件

#### HomeView (`src/views/HomeView.vue`)

- 主视觉区：大标题 + 副标题 + 搜索框 + "开始解读→"按钮
- 热门推荐区：4 张 StockCard（贵州茅台 600519 +2.3%、宁德时代 300750 -0.5%、比亚迪 002594 +1.2%、腾讯控股 00700 -0.8%），涨幅红色（#E53935），跌幅绿色（#10B981），每张卡片含趋势图标（trending-up/trending-down）
- 搜索提交 → `router.push('/stock/${code}')`
- StockCard 点击 → `router.push('/stock/${card.code}')`

#### DetailView (`src/views/DetailView.vue`)

- 导航栏：左侧返回按钮（← 图标）+ Logo，中间"财报智读"+ 股票代码（如"600519.SH"），右侧收藏星标、导出报告按钮（下载图标）、加入对比按钮（蓝色填充，git-branch 图标）、"我的"文字链接、用户头像
- 左侧栏：年份选择器（2019-2024）+ 公司基本信息卡片（行业：白酒、上市日期：2001-08-27、总市值：2.1 万亿）+ 关键指标卡片（毛利率 31.2% ↑+1.5%、净利率 747 亿 ↑+2.3%、ROE 32.5% ↑+1.8%）
- 右侧主区 Stock Header：左侧公司名称（20px 粗体）+ 股票代码（14px 灰色 Roboto Mono），右侧按钮组（加入对比蓝色填充、导出报告描边、收藏星标）
- Tab 切换：盈利能力/偿债能力/运营能力/现金流
- 图表区域："营业收入趋势"双折线图，蓝色折线（#2D6AFF）= 营业收入（亿元），绿色折线（#10B981）= 净利润（亿元），横轴 2019-2024，每个数据点旁标注数值
- AI 解读面板 + 数据表格
- onMounted → `stockStore.fetchStockData(route.params.code)`

#### UserCenterView (`src/views/UserCenterView.vue`)

- 导航栏：首页、对比、我的（高亮蓝色）三个导航项
- 用户信息卡片：头像 + 用户名 + 注册时间
- 我的收藏区域：卡片形式展示，每张卡片顶部公司名称（左）+ X 删除图标（右），中间股票代码（灰色 Roboto Mono 字体），底部"查看详情 →"蓝色链接
- 历史查询表格：列为查询时间、股票名称、股票代码、操作（查看详情链接）
- Mock 历史数据示例：2026-03-25 14:30 贵州茅台 600519、2026-03-24 10:15 宁德时代 300750、2026-03-23 16:42 比亚迪 002594、2026-03-22 09:08 腾讯控股 00700
- 底部数据来源说明

## 数据模型

### StockItem（股票列表项）

```typescript
interface StockItem {
  name: string       // 公司名称，如 "贵州茅台"
  code: string       // 股票代码，如 "600519"
  industry: string   // 所属行业，如 "白酒"
  change: number     // 涨跌幅，如 2.35 表示 +2.35%
}
```

### StockDetail（股票详情）

```typescript
interface StockDetail extends StockItem {
  marketCap: string    // 总市值，如 "2.1万亿"
  listingDate: string  // 上市日期，如 "2001-08-27"
  pe: number           // 市盈率
  pb: number           // 市净率
}
```

### FinancialData（财务数据）

```typescript
interface FinancialData {
  year: number           // 年份
  revenue: number        // 营收（亿元）
  netProfit: number      // 净利润（亿元）
  roe: number            // 净资产收益率（小数，如 0.312）
  debtRatio: number      // 资产负债率（小数，如 0.198）
  grossMargin: number    // 毛利率（小数）
  operatingCashFlow: number // 经营性现金流（亿元）
  yoyRevenue: number     // 营收同比增长率（小数）
  yoyNetProfit: number   // 净利润同比增长率（小数）
}
```

### UserInfo（用户信息）

```typescript
interface UserInfo {
  name: string         // 用户名
  avatar: string       // 头像 URL
  registerDate: string // 注册时间，ISO 格式
}
```

### FavoriteItem（收藏项）

```typescript
interface FavoriteItem {
  name: string   // 公司名称
  code: string   // 股票代码
}
```

### HistoryItem（历史查询项）

```typescript
interface HistoryItem {
  name: string   // 公司名称
  code: string   // 股票代码
  time: string   // 查询时间，格式 "YYYY-MM-DD HH:mm"
}
```

### Mock 历史查询数据

```javascript
const mockHistory = [
  { name: '贵州茅台', code: '600519', time: '2026-03-25 14:30' },
  { name: '宁德时代', code: '300750', time: '2026-03-24 10:15' },
  { name: '比亚迪', code: '002594', time: '2026-03-23 16:42' },
  { name: '腾讯控股', code: '00700', time: '2026-03-22 09:08' }
]
```

### Mock 数据结构（贵州茅台 2019-2024）

```javascript
const mockFinancialData = {
  '600519': {
    2019: { year: 2019, revenue: 854, netProfit: 412, roe: 0.272, debtRatio: 0.251, grossMargin: 0.913, operatingCashFlow: 413.85, yoyRevenue: 0.162, yoyNetProfit: 0.171 },
    2020: { year: 2020, revenue: 950, netProfit: 467, roe: 0.285, debtRatio: 0.243, grossMargin: 0.916, operatingCashFlow: 498.23, yoyRevenue: 0.112, yoyNetProfit: 0.133 },
    2021: { year: 2021, revenue: 1062, netProfit: 525, roe: 0.301, debtRatio: 0.238, grossMargin: 0.917, operatingCashFlow: 556.71, yoyRevenue: 0.118, yoyNetProfit: 0.124 },
    2022: { year: 2022, revenue: 1076, netProfit: 524, roe: 0.283, debtRatio: 0.241, grossMargin: 0.920, operatingCashFlow: 612.34, yoyRevenue: 0.013, yoyNetProfit: -0.002 },
    2023: { year: 2023, revenue: 1275, netProfit: 627, roe: 0.291, debtRatio: 0.235, grossMargin: 0.922, operatingCashFlow: 723.45, yoyRevenue: 0.185, yoyNetProfit: 0.197 },
    2024: { year: 2024, revenue: 1505, netProfit: 747, roe: 0.312, debtRatio: 0.228, grossMargin: 0.925, operatingCashFlow: 845.67, yoyRevenue: 0.180, yoyNetProfit: 0.191 }
  }
}
```


## 正确性属性

*属性（Property）是指在系统所有有效执行中都应成立的特征或行为——本质上是对系统应做什么的形式化陈述。属性是人类可读规范与机器可验证正确性保证之间的桥梁。*

### 属性 1：路由守卫正确拦截未登录用户

*对于任意* 登录状态（isLoggedIn 为 true 或 false），当导航到 `/user` 路径时，若 isLoggedIn 为 false 则最终路由应为 `/`，若 isLoggedIn 为 true 则最终路由应为 `/user`。

**验证需求：2.2**

### 属性 2：UserStore 操作一致性

*对于任意* 收藏项序列，依次调用 addFavorite 后，favorites 列表应包含所有添加的项且无重复；对任意已收藏的 code 调用 removeFavorite 后，favorites 列表应不再包含该 code；调用 login 后 isLoggedIn 应为 true，调用 logout 后 isLoggedIn 应为 false 且 userInfo 应为 null。

**验证需求：3.2**

### 属性 3：Store setter 一致性

*对于任意* 有效年份值（2019-2024 范围内的整数）和有效标签页值（'profitability'、'solvency'、'operation'、'cashflow' 之一），调用 setYear(year) 后 selectedYear 应等于 year，调用 setTab(tab) 后 selectedTab 应等于 tab。

**验证需求：3.4, 9.3, 9.8**

### 属性 4：Mock 数据完整性

*对于任意* 年份（2019 至 2024），贵州茅台的 Mock 财务数据应包含 revenue、netProfit、roe、debtRatio 四个字段，且 revenue 和 netProfit 为正数，roe 和 debtRatio 为 0 到 1 之间的小数。

**验证需求：4.4**

### 属性 5：搜索导航正确性

*对于任意* 非空股票代码字符串，在搜索框中提交该代码后，路由应导航到 `/stock/{该代码}` 路径。

**验证需求：5.2, 7.3**

### 属性 6：StockCard 渲染完整性

*对于任意* name（非空字符串）、code（非空字符串）和 change（数值）的组合，StockCard 渲染后的文本内容应包含 name、code 和 change 对应的百分比字符串。

**验证需求：8.1, 8.2**

### 属性 7：StockCard 涨跌幅颜色规则

*对于任意* change 数值，当 change > 0 时涨跌幅文字应为红色样式，当 change < 0 时应为绿色样式。

**验证需求：8.3**

### 属性 8：AIPanel 状态渲染一致性

*对于任意* loading（布尔值）和 content（字符串）的组合，当 loading 为 true 时应显示加载状态而非内容文本，当 loading 为 false 且 content 非空时应显示 content 文本。

**验证需求：11.4, 11.5**

### 属性 9：formatNumber 千分位格式化 round-trip

*对于任意* 非负整数 n，formatNumber(n) 返回的字符串去掉所有逗号后应等于 n.toString()。

**验证需求：13.1**

### 属性 10：formatPercent 百分比格式化 round-trip

*对于任意* 0 到 1 之间的小数 v（精度不超过 3 位小数），parseFloat(formatPercent(v)) 应约等于 v * 100（误差在 0.1 以内）。

**验证需求：13.2**

### 属性 11：formatDate 输出格式验证

*对于任意* 有效日期字符串，formatDate 的输出应匹配正则表达式 `/^\d{4}-\d{2}-\d{2}$/`，且解析后的日期应与输入日期表示同一天。

**验证需求：13.3**

## 错误处理

### API 层错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 网络请求失败 | 响应拦截器捕获错误，通过 Element Plus 的 ElMessage.error 显示错误提示 |
| 请求超时 | Axios 配置 timeout，超时后提示"请求超时，请稍后重试" |
| 401 未授权 | 响应拦截器检测 401 状态码，清除登录状态并重定向到首页 |
| Mock 数据不存在 | API 函数返回空数据或默认值，组件层做空状态展示 |

### 组件层错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| 路由参数无效 | DetailView 检查 route.params.code 是否有效，无效时显示"未找到该股票"提示 |
| ECharts 初始化失败 | ChartWrapper 在 try-catch 中初始化，失败时显示"图表加载失败"占位 |
| 空数据状态 | 各视图组件对 null/undefined 数据做空状态展示（如"暂无数据"） |
| 搜索输入为空 | 搜索框提交前校验输入非空，空输入不触发导航 |

### Store 层错误处理

| 错误场景 | 处理方式 |
|----------|----------|
| fetchStockData 失败 | 捕获异常，设置 currentStock 为 null，组件层展示错误状态 |
| addFavorite 重复添加 | 检查 favorites 中是否已存在相同 code，存在则忽略 |
| removeFavorite 不存在的项 | 静默忽略，不抛出异常 |

## 测试策略

### 测试框架选择

- **单元测试框架**：Vitest（与 Vite 原生集成）
- **组件测试**：@vue/test-utils + Vitest
- **属性测试库**：fast-check（JavaScript/TypeScript 属性测试库）
- **测试运行**：`vitest --run`（单次执行，非 watch 模式）

### 单元测试

单元测试聚焦于具体示例、边界情况和错误条件：

1. **工具函数测试** (`src/utils/__tests__/format.test.js`)
   - formatNumber：测试 0、负数、大数、小数等边界情况
   - formatPercent：测试 0、1、负数等边界值
   - formatDate：测试各种日期格式输入

2. **Store 测试** (`src/stores/__tests__/`)
   - UserStore：测试初始状态、login/logout 流程、收藏增删、历史记录添加
   - StockStore：测试初始状态、fetchStockData 成功/失败、setYear/setTab

3. **组件测试** (`src/components/__tests__/`)
   - StockCard：测试 props 渲染、涨跌幅颜色、click 事件触发
   - AIPanel：测试 loading 状态、content 渲染、regenerate 事件
   - ChartWrapper：测试 option 更新、resize 调用、dispose 清理
   - AppHeader：测试搜索提交、登录按钮、用户信息显示
   - AppFooter：测试文字内容渲染

4. **视图测试** (`src/views/__tests__/`)
   - HomeView：测试标题渲染、搜索导航、StockCard 展示
   - DetailView：测试面包屑、年份选择、Tab 切换、数据加载
   - UserCenterView：测试用户信息、收藏列表、历史记录

5. **路由测试** (`src/router/__tests__/`)
   - 路由映射正确性
   - 路由守卫拦截逻辑
   - scrollBehavior 行为

### 属性测试

属性测试使用 fast-check 库验证通用属性，每个测试至少运行 100 次迭代。每个属性测试必须通过注释引用设计文档中的属性编号。

1. **Feature: financial-report-assistant, Property 1: 路由守卫正确拦截未登录用户**
   - 生成随机登录状态，验证导航到 /user 的结果

2. **Feature: financial-report-assistant, Property 2: UserStore 操作一致性**
   - 生成随机收藏项序列，验证 addFavorite/removeFavorite 后列表状态正确

3. **Feature: financial-report-assistant, Property 3: Store setter 一致性**
   - 生成随机有效年份和标签页值，验证 setter 后状态一致

4. **Feature: financial-report-assistant, Property 4: Mock 数据完整性**
   - 遍历所有年份，验证数据字段存在且值域正确

5. **Feature: financial-report-assistant, Property 5: 搜索导航正确性**
   - 生成随机非空字符串作为股票代码，验证导航路径正确

6. **Feature: financial-report-assistant, Property 6: StockCard 渲染完整性**
   - 生成随机 name、code、change，验证渲染文本包含所有信息

7. **Feature: financial-report-assistant, Property 7: StockCard 涨跌幅颜色规则**
   - 生成随机正数和负数 change 值，验证颜色样式正确

8. **Feature: financial-report-assistant, Property 8: AIPanel 状态渲染一致性**
   - 生成随机 loading 和 content 组合，验证渲染行为正确

9. **Feature: financial-report-assistant, Property 9: formatNumber 千分位格式化 round-trip**
   - 生成随机非负整数，验证格式化后去逗号等于原值字符串

10. **Feature: financial-report-assistant, Property 10: formatPercent 百分比格式化 round-trip**
    - 生成随机 0-1 小数，验证格式化后解析回约等于原值

11. **Feature: financial-report-assistant, Property 11: formatDate 输出格式验证**
    - 生成随机有效日期，验证输出匹配 YYYY-MM-DD 格式

### 测试配置

```javascript
// vitest.config.js
export default {
  test: {
    environment: 'jsdom',
    globals: true,
    setupFiles: ['./src/test/setup.js']
  }
}
```

属性测试配置示例：

```javascript
import fc from 'fast-check'

// 每个属性测试至少 100 次迭代
fc.assert(
  fc.property(fc.nat(), (n) => {
    // Feature: financial-report-assistant, Property 9: formatNumber round-trip
    const formatted = formatNumber(n)
    return formatted.replace(/,/g, '') === n.toString()
  }),
  { numRuns: 100 }
)
```
