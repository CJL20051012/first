# AI 智能投研股票分析平台 — 前后端功能缺口需求文档

| 属性       | 内容                                                       |
| ---------- | ---------------------------------------------------------- |
| 文档版本   | v1.0                                                       |
| 创建日期   | 2026-04-17                                                 |
| 文档状态   | 待评审                                                     |
| 适用团队   | 前端、后端、产品、测试                                      |
| 产品名称   | AI 智能投研股票分析平台（Financial Assistant）               |

---

## 一、项目背景

本系统是一款面向个人投资者与研究分析师的 AI 智能投研股票分析平台，提供股票筛选、财务分析、AI 研报生成、多股对比等核心能力。

### 1.1 技术架构

| 层级     | 技术栈                                                                 |
| -------- | ---------------------------------------------------------------------- |
| 前端     | Vue 3 + Vite + Pinia + Vue Router + Tailwind CSS + Lucide Icons        |
| 后端     | Spring Boot 2.x + MyBatis-Plus + MySQL + Redis                        |
| AI 能力  | 可切换 Mock / 模板 / DeepSeek 外部大模型（`app.ai.provider` 控制）     |
| 数据源   | AKShare（Python 脚本获取 A 股行情与财务数据）                           |
| 部署     | Docker Compose（mysql + redis + backend + frontend）                   |
| API 规范 | RESTful，统一 `Result<T>` 包装，JWT 鉴权                               |

### 1.2 当前 API 端点统计

| 控制器               | 前缀                | 端点数 |
| -------------------- | ------------------- | ------ |
| AIController         | `/api/ai`           | 1      |
| CompareController    | `/api/compare`      | 3      |
| UserController       | `/api/user`         | 7      |
| StockController      | `/api/stock`        | 6      |
| ResearchController   | `/api/research`     | 6      |
| AdminSystemController| `/api/admin/system` | 1      |
| SystemController     | `/api/system`       | 1      |
| **合计**             |                     | **25** |

---

## 二、文档目的

本文档基于前后端代码逐行审计结果，梳理以下两类功能缺口：

1. **前端已设计但后端尚未支持的功能**：前端 UI 已实现或已预留，但后端接口完全缺失或返回字段不足。
2. **后端已提供但前端未接入的功能**：后端接口已可用，但前端页面尚未消费或仅使用静态数据。

目标：为研发团队提供一份可直接排期、逐条拆分任务的工作清单，消除前后端信息差，推进产品闭环。

---

## 三、功能缺口总览

| 分类                     | 完全未实现 | 字段缺失 | 部分实现 | 合计 |
| ------------------------ | ---------- | -------- | -------- | ---- |
| 前端待后端支持（首页）   | 6          | 0        | 1        | 7    |
| 前端待后端支持（股票）   | 1          | 5        | 2        | 8    |
| 前端待后端支持（用户）   | 4          | 1        | 0        | 5    |
| 前端待后端支持（通知）   | 3          | 0        | 0        | 3    |
| 后端待前端接入           | —          | —        | —        | 10   |
| **合计**                 |            |          |          | **33** |

---

## 四、前端待后端支持清单

### 4.1 首页 / 工作台模块

#### GAP-H01：首页行情条 — 市场指数实时数据

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/home/MarketStrip.vue` |
| 接口路径   | `GET /api/market/indices` |
| 入参       | `codes?: string[]`（指数代码列表，缺省返回默认五大指数） |
| 返回字段   | `code`, `name`, `point`, `change`, `changePercent`, `updateTime` |
| 缺失程度   | **完全未实现** — 后端无 `MarketController`，无 `t_market_index` 表 |
| 影响范围   | 首页顶部行情条目前展示硬编码数据；`HomeView.vue` 显示"待接入" |
| 实现价值   | 用户进入首页即可感知市场温度，提升专业感与信任度 |
| 风险点     | 需引入实时/近实时行情数据源（AKShare 或第三方），注意交易日/非交易日逻辑及数据刷新频率 |

#### GAP-H02：自选股实时行情

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/home/Sidebar.vue`（自选股区域，当前硬编码 5 只静态股票） |
| 接口路径   | `GET /api/user/favorites/quotes` |
| 入参       | 无（基于登录态自动获取用户自选列表） |
| 返回字段   | `stockCode`, `stockName`, `price`, `change`, `changePercent`, `industry` |
| 缺失程度   | **部分实现** — 后端 `GET /api/user/favorites` 已存在但 `FavoriteView` 缺少 `price`/`change`/`changePercent`/`industry` 字段 |
| 影响范围   | 首页侧边栏无法展示用户真实自选股行情 |
| 实现价值   | 核心用户黏性功能，用户登录后即可看到自选股实时变动 |
| 风险点     | 需要关联 `t_quote_snapshot` 表获取最新报价；`FavoriteView` DTO 需扩展字段；未登录用户需降级展示 |

#### GAP-H03：财经快讯

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/home/Sidebar.vue`（快讯列表，当前硬编码） |
| 接口路径   | `GET /api/news/financial` |
| 入参       | `keyword?`, `page`, `size`, `dateRange?` |
| 返回字段   | `id`, `title`, `source`, `publishTime`, `url`, `summary` |
| 缺失程度   | **完全未实现** — 后端无新闻相关 Controller/Service/Entity；`HomeView.vue` 注释："当前未接入新闻接口" |
| 影响范围   | 首页信息流缺乏时效性内容 |
| 实现价值   | 提供财经资讯入口，增强平台信息密度 |
| 风险点     | 需引入第三方财经新闻 API 或爬虫方案；涉及内容合规审核 |

#### GAP-H04：AI 情报追踪

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/home/BentoGrid.vue`（"AI 秒级情报追踪"区域，当前硬编码） |
| 接口路径   | `GET /api/intelligence/signals` |
| 入参       | `stockCode?`, `industry?`, `page`, `size` |
| 返回字段   | `id`, `type`（机构调研/财报异动/政策解读等）, `title`, `summary`, `relatedStock`, `publishTime` |
| 缺失程度   | **完全未实现** — 后端无情报相关模块；`HomeView.vue` 注释："AI 情报流接口接入后会展示" |
| 影响范围   | 首页 AI 差异化卖点区域为空态或假数据 |
| 实现价值   | 平台核心差异化功能，提升 AI 感知度 |
| 风险点     | 需设计情报生成 Pipeline（基于财报/公告变动触发 AI 摘要）；计算成本需评估 |

#### GAP-H05：热门板块

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/home/BentoGrid.vue`（"今日热门板块"区域，当前硬编码） |
| 接口路径   | `GET /api/market/sectors/hot` |
| 入参       | `date?`, `limit?` |
| 返回字段   | `sectorName`, `changePercent`, `turnoverAmount`, `leadingStock`, `stockCount` |
| 缺失程度   | **完全未实现** — 后端无板块行情模块；`HomeView.vue` 注释："当前后端未提供板块行情接口" |
| 影响范围   | 首页热门板块区域为空态或假数据 |
| 实现价值   | 帮助用户快速识别市场热点方向 |
| 风险点     | 需板块分类数据与个股归属映射；AKShare 可提供板块行情但需定时同步 |

#### GAP-H06：会员升级

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/home/Sidebar.vue`（"立即升级会员"按钮） |
| 接口路径   | `POST /api/user/membership/upgrade` |
| 入参       | `planCode`, `paymentChannel?` |
| 返回字段   | `orderId`, `payUrl`, `expireTime` |
| 缺失程度   | **完全未实现** — 无会员体系（User 实体仅 `role: USER/ADMIN`，无会员等级字段） |
| 影响范围   | 会员入口为纯展示，无法完成购买转化 |
| 实现价值   | 商业化基础能力 |
| 风险点     | 涉及支付集成、订单系统、权益配置等，工程量较大 |

#### GAP-H07：偏好设置

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/layout/Navbar.vue`（设置按钮，前端 tooltip 显示"偏好设置暂未接入后端"） |
| 接口路径   | `GET/PUT /api/user/preferences` |
| 入参       | PUT: `compactMode?`, `chartPreference?` |
| 返回字段   | `compactMode`, `chartPreference`, `updateTime` |
| 缺失程度   | **完全未实现** — 后端无偏好表/接口；前端仅本地提示 |
| 影响范围   | 用户设置无法跨设备同步 |
| 实现价值   | 提升个性化体验，中低优先级 |
| 风险点     | 需新增 `t_user_preference` 表；低复杂度 |

---

### 4.2 股票 / 搜索 / 选股模块

#### GAP-S01：股票详情缺少 `price` 字段

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/DetailView.vue`（顶部行情展示区） |
| 接口路径   | `GET /api/stock/detail/{code}` |
| 缺失字段   | `price`（最新股价） |
| 当前状态   | `StockBasic` 实体的 transient 字段仅有 `change`, `pe`, `pb`, `marketCap`，无 `price` |
| 缺失程度   | **字段缺失** |
| 影响范围   | 股票详情页无法展示当前股价，为核心信息缺失 |
| 实现价值   | **极高** — 股价是投资者查看个股的第一信息 |
| 风险点     | 需从 `t_quote_snapshot.close_price` 关联查询；需确保数据时效性 |

#### GAP-S02：股票列表缺少 `price` 字段

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | 首页热门股票、对比候选列表 |
| 接口路径   | `GET /api/stock/list` |
| 缺失字段   | `price` |
| 缺失程度   | **字段缺失** — 同 GAP-S01 根因 |
| 影响范围   | 所有股票列表场景均无法展示股价 |
| 实现价值   | 高 |
| 风险点     | 同 GAP-S01 |

#### GAP-S03：搜索结果缺少 `price` 和 `score`

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/SearchResultsView.vue`（搜索结果卡片展示 `price`, `score`, `change`） |
| 接口路径   | `GET /api/stock/search` |
| 缺失字段   | `price`（最新股价）, `score`（搜索匹配度/评分） |
| 缺失程度   | **字段缺失** |
| 影响范围   | 搜索结果卡片关键信息缺失 |
| 实现价值   | 高 — 搜索是核心用户路径 |
| 风险点     | `score` 可基于关键词匹配度计算或复用 `factorScore`；`price` 同 GAP-S01 |

#### GAP-S04：搜索筛选参数不足

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/SearchResultsView.vue`（行业、市场、日期筛选器） |
| 接口路径   | `GET /api/stock/search` |
| 当前状态   | 仅支持 `keyword` 参数，固定最多返回 20 条，无分页 |
| 需增加参数 | `industry?`, `market?`, `page?`, `size?` |
| 缺失程度   | **部分实现** |
| 影响范围   | 搜索结果无法按行业/市场过滤，数据量大时无分页 |
| 实现价值   | 中 |
| 风险点     | 需修改 `StockServiceImpl.searchStocks()` 方法签名，并在 SQL 层添加条件 |

#### GAP-S05：搜索研报 Tab

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/SearchResultsView.vue`（"研报(0)" Tab，静态占位） |
| 接口路径   | `GET /api/search/reports` |
| 入参       | `keyword`, `industry?`, `dateRange?`, `page`, `size` |
| 缺失程度   | **部分实现** — 现有 `/api/research/reports` 面向登录用户个人快照，不支持公共关键词搜索聚合 |
| 影响范围   | 搜索页"研报"Tab 始终显示 0 条 |
| 实现价值   | 中 — 增强搜索维度 |
| 风险点     | 需要决策是否开放研报公共搜索，或仅搜索用户已保存的研报快照 |

#### GAP-S06：搜索观点 Tab

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/SearchResultsView.vue`（"观点(0)" Tab 与风险观点空态；前端注释："当前后端尚未提供搜索关联的风险观点接口"） |
| 接口路径   | `GET /api/search/viewpoints` |
| 入参       | `keyword`, `industry?`, `dateRange?`, `page`, `size` |
| 缺失程度   | **完全未实现** |
| 影响范围   | 搜索页两个 Tab 均无内容 |
| 实现价值   | 中 — 依赖观点数据来源（AI 生成或第三方） |
| 风险点     | 需要设计"观点"数据模型，是否由 AI 实时生成或预生成存储 |

#### GAP-S07：选股器 PE 区间参数

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/ScreenerView.vue`（PE Min/Max 输入框） |
| 接口路径   | `GET /api/stock/screener` |
| 缺失参数   | `minPe`, `maxPe` |
| 当前状态   | `StockScreenerQuery` DTO 未定义 PE 区间参数 |
| 缺失程度   | **字段缺失** |
| 影响范围   | 选股器 PE 筛选无效 |
| 实现价值   | 高 — PE 是最常用的估值筛选指标 |
| 风险点     | 需在 `StockScreenerQuery` 添加字段并在 SQL 中关联 `t_quote_snapshot.pe` |

#### GAP-S08：选股器市场板块筛选

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/ScreenerView.vue`（全部 A 股/主板/创业板/科创板 Segmented Control） |
| 接口路径   | `GET /api/stock/screener` |
| 缺失参数   | `market` 或 `board` |
| 当前状态   | 前端仅按股票代码前缀（300/688 等）在客户端过滤 |
| 缺失程度   | **字段缺失** — `StockScreenerQuery` 无 `market` 参数 |
| 影响范围   | 客户端过滤不可靠（代码前缀非严格判断标准），分页场景下结果不准确 |
| 实现价值   | 高 |
| 风险点     | `StockBasic.market` 字段已存在，只需在 DTO 和 SQL 层补齐 |

---

### 4.3 用户中心 / 个人工作台模块

#### GAP-U01：自选股列表字段不足

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/UserCenterView.vue`（自选股展示区） |
| 接口路径   | `GET /api/user/favorites` |
| 缺失字段   | `industry`, `price`, `change`, `marketCap` |
| 当前状态   | `FavoriteView` DTO 仅含 `stockCode`, `stockName`, `tags`, `note`, `researchStatus`, `createTime` |
| 缺失程度   | **字段缺失** |
| 影响范围   | 用户中心自选股列表无法展示行情与行业信息 |
| 实现价值   | 高 |
| 风险点     | 需关联 `t_stock_basic`（industry）和 `t_quote_snapshot`（price/change/marketCap）表 |

#### GAP-U02：数据导入

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/UserCenterView.vue`（"导入数据"文件选择按钮） |
| 接口路径   | `POST /api/user/import` |
| 入参       | `multipart file`, `type?`（自选股/历史记录/研究资料） |
| 缺失程度   | **完全未实现** |
| 影响范围   | 用户无法批量导入自选股 |
| 实现价值   | 中 — 降低迁移成本 |
| 风险点     | 需要文件格式校验、大小限制、异步处理；CSV/Excel 解析 |

#### GAP-U03：研报草稿

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/UserCenterView.vue`（"创建研报"按钮，当前写入 localStorage） |
| 接口路径   | `POST /api/research/drafts`（创建）、`GET /api/research/drafts`（列表） |
| 入参       | POST: `title`, `stockCode?`, `content?`, `source?`；GET: `page`, `size`, `status?` |
| 缺失程度   | **完全未实现** — 当前仅 localStorage 存储 |
| 影响范围   | 研报草稿无法跨设备同步，数据易丢失 |
| 实现价值   | 中 |
| 风险点     | 需新增 `t_research_draft` 表；需考虑与已有 `t_report_snapshot` 的关系 |

#### GAP-U04：选股方案持久化

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/ScreenerView.vue`（"保存当前方案"，当前写入 localStorage，最多 8 条） |
| 接口路径   | `POST /api/user/screener-plans`（保存）、`GET /api/user/screener-plans`（列表）、`DELETE /api/user/screener-plans/{id}` |
| 入参       | POST: `name`, `market`, `peMin?`, `peMax?`, `filters` |
| 缺失程度   | **完全未实现** |
| 影响范围   | 选股方案无法跨设备同步 |
| 实现价值   | 低 — localStorage 方案短期可用 |
| 风险点     | 需新增 `t_screener_plan` 表；filters 字段建议 JSON 存储 |

#### GAP-U05：用户数据导入

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/views/UserCenterView.vue`（"导入数据"交互） |
| 接口路径   | `POST /api/user/import` |
| 缺失程度   | **完全未实现** |
| 影响范围   | 无法从外部系统迁移用户数据 |
| 实现价值   | 中 |
| 风险点     | 同 GAP-U02 |

---

### 4.4 通知 / 设置模块

#### GAP-N01：通知列表

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/layout/AppHeader.vue`（通知 Popover，当前仅静态引导到研报中心） |
| 接口路径   | `GET /api/notifications` |
| 入参       | `page`, `size`, `unreadOnly?` |
| 返回字段   | `id`, `type`, `title`, `content`, `read`, `createTime` |
| 缺失程度   | **完全未实现** — 无通知表/服务 |
| 影响范围   | 用户无法接收研报提醒、数据同步提醒、异动提醒 |
| 实现价值   | 中 |
| 风险点     | 需新增 `t_notification` 表与推送机制 |

#### GAP-N02：通知已读标记

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | 通知面板（当前无已读操作） |
| 接口路径   | `PATCH /api/notifications/{id}/read` |
| 缺失程度   | **完全未实现** — 依赖 GAP-N01 |
| 影响范围   | 无法区分已读/未读通知 |
| 实现价值   | 低（依赖 GAP-N01 先行） |
| 风险点     | 无额外风险 |

#### GAP-N03：偏好设置持久化

| 属性       | 内容 |
| ---------- | ---- |
| 前端位置   | `src/components/layout/AppHeader.vue`（紧凑浏览、图表偏好，仅本地提示） |
| 接口路径   | `PUT /api/user/preferences` |
| 缺失程度   | **完全未实现** — 同 GAP-H07 |
| 影响范围   | 偏好设置无法跨设备同步 |
| 实现价值   | 低 |
| 风险点     | 同 GAP-H07 |

---

## 五、后端待前端接入清单

以下接口后端已实现，但前端尚未开发或未完整消费。

#### GAP-B01：AI 解读接口

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `POST /api/ai/interpret`（入参：`stockCode`, `year`） |
| 返回字段     | `content`, `provider`, `source`, `fallback`, `generatedAt` |
| 前端现状     | `useAI` composable 已存在但未被 `DetailView.vue` 主流程使用；`DetailView` 直接使用 store |
| 接入建议     | 在 `DetailView.vue` 的 AI 分析区域接入 `useAI` composable 或通过 store 调用 |
| 优先级       | **高** — AI 解读是产品核心差异化功能 |
| 影响范围     | 个股详情页 AI 分析面板 |
| 实现价值     | 直接体现平台 AI 能力 |
| 风险点       | 需确认 `useAI` composable 与 store 的调用关系，避免重复请求 |

#### GAP-B02：单年财务数据

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/stock/financial/{code}?year=` |
| 返回字段     | `year`, `revenue`, `netProfit`, `grossMargin`, `roe`, `debtRatio`, `operatingCashFlow`, `yoyRevenue`, `yoyNetProfit` |
| 前端现状     | `useStockData` composable 存在但未使用；`DetailView` 主要使用 `/financial-trend/{code}` |
| 接入建议     | 在年度切换后调用单年接口刷新，避免每次拉取全量趋势数据 |
| 优先级       | **中** |
| 影响范围     | 股票详情页年度切换性能 |
| 实现价值     | 减少数据传输量，提升年度切换响应速度 |
| 风险点       | 需处理 `useStockData` 与 store 的状态协调 |

#### GAP-B03：选股器高级筛选条件

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/stock/screener` |
| 已支持参数   | `maxDebtRatio`, `minYoyNetProfit`, `minFactorScore` |
| 前端现状     | `screenerStore` 中有字段定义，但 `ScreenerView.vue` 页面未提供对应输入控件 |
| 接入建议     | 在选股器页面添加"高级筛选"展开面板，包含资产负债率上限、净利润增速下限、因子评分下限 |
| 优先级       | **高** — 扩展选股维度 |
| 影响范围     | 选股器页面 |
| 实现价值     | 满足专业用户精细化选股需求 |
| 风险点       | UI 空间有限，需设计折叠/展开交互 |

#### GAP-B04：选股器排序

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/stock/screener`（`sortBy`, `order` 参数已支持） |
| 可排序字段   | `code`, `name`, `roe`, `debtRatio`, `yoyRevenue`, `yoyNetProfit`, `change`, `factorScore` 及五维子分 |
| 前端现状     | Store 默认传参但页面无排序切换交互 |
| 接入建议     | 在结果表头添加可点击排序图标 |
| 优先级       | **中** |
| 影响范围     | 选股器结果表 |
| 实现价值     | 基础表格交互，用户预期标配 |
| 风险点       | 无 |

#### GAP-B05：选股器分页

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/stock/screener`（`page`, `size` 参数已支持，后端返回 `PageResult`） |
| 前端现状     | Store 接收分页结果，但页面仅展示前 8 条且无分页控件 |
| 接入建议     | 在结果列表底部添加分页器组件 |
| 优先级       | **高** — 当前截断数据导致用户误判筛选结果 |
| 影响范围     | 选股器页面 |
| 实现价值     | 完整展示筛选结果 |
| 风险点       | 无 |

#### GAP-B06：首页真实研报

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/research/reports`（已支持分页、关键词、年份、排序、时间范围筛选） |
| 前端现状     | `HomePage.vue` 的 `ResearchReports.vue` 组件使用硬编码静态数组（两张外部图片卡片）；`HomeView.vue`（旧首页）已有接入逻辑 |
| 接入建议     | 在 `ResearchReports.vue` 中登录态下调用 `getResearchReports`，取最新 2 条快照；未登录降级显示引导 |
| 优先级       | **中** |
| 影响范围     | 首页精选研报区域 |
| 实现价值     | 展示用户真实产出，提升参与感 |
| 风险点       | 新用户无研报时需设计空态引导 |

#### GAP-B07：首页真实自选

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/user/favorites` |
| 前端现状     | `Sidebar.vue` 使用 5 只硬编码静态股票 |
| 接入建议     | 登录态下调用 `getFavorites` 替换静态数据；未登录显示默认推荐或引导注册 |
| 优先级       | **高** — 核心用户黏性功能 |
| 影响范围     | 首页侧边栏 |
| 实现价值     | 让首页反映用户真实关注 |
| 风险点       | 需同时解决 GAP-U01（字段不足）；未登录降级策略需设计 |

#### GAP-B08：搜索历史增强

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/user/history` |
| 前端现状     | `UserCenterView.vue` 已展示历史，但搜索页未使用历史数据增强搜索体验 |
| 接入建议     | 在搜索输入框 focus 时展示最近搜索记录作为快捷入口 |
| 优先级       | **低** |
| 影响范围     | 搜索页 |
| 实现价值     | 提升搜索便捷性 |
| 风险点       | 无 |

#### GAP-B09：研究备注多入口

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/research/note/{stockCode}`, `POST /api/research/note` |
| 前端现状     | 研报中心详情抽屉已接入编辑；个股详情页和用户中心仅展示或未提供编辑入口 |
| 接入建议     | 在 `DetailView.vue` 添加"我的观察笔记"可编辑区域 |
| 优先级       | **中** |
| 影响范围     | 个股详情页 |
| 实现价值     | 缩短用户记录研究心得的路径 |
| 风险点       | 需处理多入口编辑的并发冲突（以最后保存为准或提示冲突） |

#### GAP-B10：系统状态兼容入口

| 属性         | 内容 |
| ------------ | ---- |
| 后端接口     | `GET /api/system/sync-status` |
| 前端现状     | 前端统一调用 `/api/admin/system/sync-status`，未使用该兼容路径 |
| 接入建议     | 低优先级 — 保持现有路径即可，或后续统一为一个路径 |
| 优先级       | **低** |
| 影响范围     | 系统管理页 |
| 实现价值     | 无实质新增价值 |
| 风险点       | 建议后端统一为一个入口，废弃冗余路径 |

---

## 六、优先级排序与迭代排期建议

### 6.1 优先级评定标准

| 等级 | 定义                                                                 |
| ---- | -------------------------------------------------------------------- |
| P0   | 核心用户路径阻断或关键数据缺失，直接影响产品可用性                   |
| P1   | 重要功能增强，影响用户体验完整度，无替代方案                         |
| P2   | 体验优化或锦上添花功能，有 localStorage 等临时替代方案               |
| P3   | 长期规划或商业化功能，当前阶段非必需                                 |

### 6.2 迭代排期建议

#### Sprint 1：核心数据补全（建议 1~2 周）

| 编号     | 缺口名称                 | 优先级 | 工作量估算 | 负责端   |
| -------- | ------------------------ | ------ | ---------- | -------- |
| GAP-S01  | 股票详情补充 `price`     | P0     | 0.5d 后端  | 后端     |
| GAP-S02  | 股票列表补充 `price`     | P0     | 与 S01 合并 | 后端    |
| GAP-S03  | 搜索结果补充 `price`     | P0     | 与 S01 合并 | 后端    |
| GAP-U01  | 自选股列表扩展字段       | P0     | 1d 后端    | 后端     |
| GAP-S07  | 选股器增加 PE 区间       | P0     | 0.5d 后端  | 后端     |
| GAP-S08  | 选股器增加 market 参数   | P0     | 0.5d 后端  | 后端     |
| GAP-B05  | 选股器接入分页           | P0     | 0.5d 前端  | 前端     |
| GAP-B03  | 选股器接入高级筛选       | P1     | 1d 前端    | 前端     |
| GAP-B04  | 选股器接入排序           | P1     | 0.5d 前端  | 前端     |

#### Sprint 2：首页真实数据接入（建议 1~2 周）

| 编号     | 缺口名称                 | 优先级 | 工作量估算 | 负责端   |
| -------- | ------------------------ | ------ | ---------- | -------- |
| GAP-B07  | 首页接入真实自选         | P1     | 1d 前端    | 前端     |
| GAP-H02  | 自选股实时行情字段补全   | P1     | 1d 后端    | 后端     |
| GAP-B01  | DetailView 接入 AI 解读  | P1     | 1d 前端    | 前端     |
| GAP-B06  | 首页接入真实研报         | P1     | 0.5d 前端  | 前端     |
| GAP-B09  | 个股详情页接入研究备注   | P1     | 0.5d 前端  | 前端     |
| GAP-S04  | 搜索增加筛选参数         | P1     | 1d 后端    | 后端     |

#### Sprint 3：首页行情与市场数据（建议 2~3 周）

| 编号     | 缺口名称                 | 优先级 | 工作量估算 | 负责端       |
| -------- | ------------------------ | ------ | ---------- | ------------ |
| GAP-H01  | 首页市场指数行情         | P1     | 3d 后端    | 后端         |
| GAP-H05  | 热门板块                 | P1     | 2d 后端    | 后端         |
| GAP-B02  | 单年财务数据按需加载     | P2     | 0.5d 前端  | 前端         |
| GAP-B08  | 搜索历史快捷入口         | P2     | 0.5d 前端  | 前端         |

#### Sprint 4：内容与通知体系（建议 2~3 周）

| 编号     | 缺口名称                 | 优先级 | 工作量估算 | 负责端       |
| -------- | ------------------------ | ------ | ---------- | ------------ |
| GAP-H03  | 财经快讯                 | P2     | 3d 后端    | 后端         |
| GAP-H04  | AI 情报追踪             | P2     | 5d 后端    | 后端 + AI    |
| GAP-N01  | 通知列表                 | P2     | 2d 后端    | 后端         |
| GAP-N02  | 通知已读标记             | P2     | 0.5d 后端  | 后端         |
| GAP-S05  | 搜索研报 Tab             | P2     | 1d 后端    | 后端         |
| GAP-S06  | 搜索观点 Tab             | P2     | 3d 后端    | 后端 + AI    |

#### Sprint 5：用户体验与持久化（建议 1~2 周）

| 编号     | 缺口名称                 | 优先级 | 工作量估算 | 负责端   |
| -------- | ------------------------ | ------ | ---------- | -------- |
| GAP-H07  | 偏好设置持久化           | P2     | 1d 全栈    | 全栈     |
| GAP-U02  | 数据导入                 | P2     | 2d 后端    | 后端     |
| GAP-U03  | 研报草稿服务端化         | P2     | 2d 全栈    | 全栈     |
| GAP-U04  | 选股方案持久化           | P3     | 1d 全栈    | 全栈     |
| GAP-B10  | 统一系统状态路径         | P3     | 0.5d 后端  | 后端     |

#### 远期规划

| 编号     | 缺口名称                 | 优先级 | 工作量估算 | 说明                           |
| -------- | ------------------------ | ------ | ---------- | ------------------------------ |
| GAP-H06  | 会员升级体系             | P3     | 10d+ 全栈  | 涉及支付、订单、权益，独立项目  |
| GAP-N03  | 偏好设置扩展             | P3     | 与 H07 合并 | 同 GAP-H07                    |

---

## 七、接口规范说明

### 7.1 统一响应格式

所有接口返回 `Result<T>` 包装：

```json
{
  "code": 200,
  "message": "success",
  "errorKey": null,
  "data": { ... }
}
```

错误响应：

```json
{
  "code": 400,
  "message": "参数校验失败：stockCode 不能为空",
  "errorKey": "VALIDATION_ERROR",
  "data": null
}
```

### 7.2 分页响应格式

分页接口统一返回 `PageResult<T>`：

```json
{
  "records": [ ... ],
  "total": 128,
  "page": 1,
  "size": 20
}
```

### 7.3 鉴权规则

| 接口前缀             | 鉴权要求                                       |
| -------------------- | ---------------------------------------------- |
| `/api/stock/*`       | 公开，无需 Token                                |
| `/api/compare/*`     | 公开，无需 Token                                |
| `/api/ai/interpret`  | 公开，无需 Token                                |
| `/api/user/login`    | 公开                                           |
| `/api/user/register` | 公开                                           |
| `/api/research/report/{code}` | 公开（仅 GET）                         |
| 其他 `/api/*`        | 需 `Authorization: Bearer <JWT>` 请求头        |
| `/api/admin/*`       | 需 JWT + 用户角色为 `ADMIN`                     |

### 7.4 新增接口命名约定

| 规则                   | 说明                                                      |
| ---------------------- | --------------------------------------------------------- |
| 路径命名               | 小写，连字符分隔，如 `/api/market/sectors/hot`             |
| 查询参数               | camelCase，如 `minPe`, `maxPe`, `unreadOnly`              |
| 请求体                 | camelCase JSON                                            |
| 新增 Controller        | `MarketController`, `NotificationController`, `IntelligenceController` |
| 新增 DTO 命名          | 请求：`XxxRequest`；响应：`XxxView` 或 `XxxResponse`      |
| 参数校验               | 使用 `@Valid` + JSR 303 注解                               |

### 7.5 新增字段建议 — `price` 统一方案

建议在 `StockBasic` 实体中增加 transient 字段 `price`，在 `StockServiceImpl` 的查询方法中统一从 `t_quote_snapshot` 关联查询最新收盘价：

| 字段       | 类型     | 来源                                    |
| ---------- | -------- | --------------------------------------- |
| `price`    | `Double` | `t_quote_snapshot.close_price`（最新交易日）|

影响接口：`/api/stock/list`、`/api/stock/detail/{code}`、`/api/stock/search`、`/api/stock/screener`。

---

## 八、后续迭代建议

### 8.1 技术债清理

1. **Dev Fallback 机制**：当前前端 `api/dev-fallback.js` 在开发模式下静默返回假数据，可能掩盖真实 API 问题。建议在后端接口逐步完善后，分模块移除 fallback，改用后端 Mock 模式（`app.data.mode=mock`）统一管理。

2. **选股器前端过滤 vs 后端过滤**：当前市场板块筛选在前端按代码前缀过滤，应迁移至后端 SQL 层（`StockBasic.market` 字段已存在）。

3. **静态数据清理**：`src/constants/figma-mock.js` 和 `src/api/mock.js` 中的 Mock 数据在接口补全后应逐步废弃。

### 8.2 数据源扩展

1. **行情数据实时性**：当前 `t_quote_snapshot` 依赖定时任务（工作日 18:00）同步，非实时。如需盘中数据，需引入 WebSocket 或更高频的轮询机制。

2. **新闻与情报**：GAP-H03（财经快讯）和 GAP-H04（AI 情报）依赖外部数据源，建议优先调研可用的免费/付费 API，评估合规性后再排期开发。

3. **板块行情**：AKShare 提供板块行情接口，可复用现有 `AkshareCliClient` 架构。

### 8.3 前端组件化建议

1. 首页 `MarketStrip`、`BentoGrid`、`Sidebar` 组件当前使用纯静态数据，建议按照 `DetailView` + Store 模式统一改造为数据驱动组件。

2. 搜索页的"研报"和"观点"Tab 在后端接口就绪前，建议保持当前空态提示文案，避免展示误导性假数据。

### 8.4 选股器字段映射

前端 `ScreenerView.vue` 使用 `revenueGrowth` 字段名展示营收增速，而后端返回字段为 `yoyRevenue`。建议：
- 方案 A（推荐）：前端统一映射为 `yoyRevenue`，与后端对齐
- 方案 B：后端在返回 DTO 中增加 `revenueGrowth` 别名字段

---

*本文档基于 2026-04-17 代码审计结果编写，内容严格限于已发现的功能缺口，不包含假设性业务逻辑。如有疑问请联系产品或技术负责人。*
