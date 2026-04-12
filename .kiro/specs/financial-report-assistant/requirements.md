# 需求文档

## 简介

财报智能解读助手（Financial Report AI Assistant）是一个基于 Vue 3 + Vite + Pinia + Vue Router + Element Plus + ECharts 构建的前端单页应用。该系统为用户提供股票财报数据展示、图表趋势可视化和 AI 智能解读功能，帮助用户轻松理解上市公司财务状况。系统包含首页搜索与推荐、财报详情展示、用户中心三大核心页面，所有后端数据均使用 Mock 模拟。

## 术语表

- **App**: 财报智能解读助手前端应用，基于 Vue 3 构建的单页应用程序
- **Router**: Vue Router 4 路由管理器，负责页面导航和路由守卫
- **Store**: Pinia 状态管理仓库，管理全局应用状态
- **UserStore**: 用户状态仓库，管理登录状态、用户信息、收藏和历史记录
- **StockStore**: 股票状态仓库，管理当前股票、财务数据、选中年份和选中标签页
- **APIClient**: 基于 Axios 封装的 HTTP 请求客户端，包含请求/响应拦截器
- **StockAPI**: 股票相关 API 模块，提供股票列表、详情、财务数据和 AI 解读接口（Mock 实现）
- **UserAPI**: 用户相关 API 模块，提供登录、收藏和历史记录接口（Mock 实现）
- **AppHeader**: 全局顶部导航栏组件，包含 Logo、搜索框和登录状态
- **AppFooter**: 全局底部组件，显示数据来源说明
- **StockCard**: 股票卡片组件，展示公司名称、股票代码、涨跌幅和趋势图标
- **ChartWrapper**: ECharts 图表封装组件，负责图表渲染和响应式适配
- **AIPanel**: AI 解读面板组件，展示 AI 生成的财报解读文本
- **HomeView**: 首页视图，包含主视觉区、搜索入口和热门公司推荐
- **DetailView**: 财报详情页视图，包含年份选择、指标卡片、图表、AI 解读和数据表格
- **UserCenterView**: 用户中心页视图，包含用户信息、收藏列表和历史查询
- **FinancialData**: 财务数据对象，包含 revenue（营收）、netProfit（净利润）、roe（净资产收益率）、debtRatio（资产负债率）等字段
- **MockData**: 模拟数据，包含贵州茅台 2019-2024 年的完整财务数据

## 需求

### 需求 1：项目初始化与构建配置

**用户故事：** 作为开发者，我希望项目具备完整的构建配置和依赖管理，以便能够通过 `npm install && npm run dev` 正常启动开发环境。

#### 验收标准

1. THE App SHALL 使用 Vite 作为构建工具，并在 vite.config.js 中配置 Vue 插件、Element Plus 自动导入和 `@` 路径别名（指向 src 目录）
2. THE App SHALL 在 package.json 中声明以下依赖：vue 3、vue-router 4、pinia、element-plus、echarts、axios、dayjs，并提供 dev、build、preview 三个脚本命令
3. THE App SHALL 在 .env.development 文件中定义环境变量 VITE_API_BASE_URL 值为 `http://localhost:8080/api`
4. THE App SHALL 遵循以下目录结构：src/ 下包含 api/、assets/、components/、composables/、router/、stores/、styles/、utils/、views/ 目录，以及 App.vue 和 main.js 入口文件

### 需求 2：路由配置与导航守卫

**用户故事：** 作为用户，我希望通过 URL 访问不同页面，并在未登录时被阻止访问用户中心，以保护个人数据安全。

#### 验收标准

1. THE Router SHALL 配置路径 `/` 映射到 HomeView 组件、路径 `/stock/:code` 映射到 DetailView 组件、路径 `/user` 映射到 UserCenterView 组件
2. WHEN 用户导航到 `/user` 路径时，THE Router SHALL 检查 UserStore 中的 isLoggedIn 状态，若为 false 则重定向到 `/` 首页
3. WHEN 路由切换完成时，THE Router SHALL 通过 scrollBehavior 将页面滚动位置重置到顶部（top: 0）

### 需求 3：全局状态管理

**用户故事：** 作为开发者，我希望通过集中式状态管理来共享用户和股票数据，以便各组件间数据保持一致。

#### 验收标准

1. THE UserStore SHALL 管理以下状态：isLoggedIn（布尔值）、userInfo（用户信息对象）、favorites（收藏列表数组）、history（历史查询数组）
2. THE UserStore SHALL 提供以下操作方法：login（登录）、logout（登出）、addFavorite（添加收藏）、removeFavorite（移除收藏）、addHistory（添加历史记录）
3. THE StockStore SHALL 管理以下状态：currentStock（当前股票对象）、financialData（财务数据对象）、selectedYear（选中年份，默认值 2024）、selectedTab（选中标签页，默认值 'profitability'）
4. THE StockStore SHALL 提供以下操作方法：fetchStockData（获取股票数据）、setYear（设置选中年份）、setTab（设置选中标签页）

### 需求 4：API 封装与 Mock 数据

**用户故事：** 作为开发者，我希望有统一的 API 封装层和完整的 Mock 数据，以便在无后端服务时也能正常开发和演示。

#### 验收标准

1. THE APIClient SHALL 创建 Axios 实例，配置 baseURL 从环境变量 VITE_API_BASE_URL 读取，并设置请求拦截器（添加 Authorization 头）和响应拦截器（统一错误处理）
2. THE StockAPI SHALL 提供以下 Mock 接口：getStockList（返回股票列表）、getStockDetail（返回股票详情）、getFinancialData（返回财务数据）、getAIInterpretation（返回 AI 解读文本）
3. THE UserAPI SHALL 提供以下 Mock 接口：login（模拟登录）、getFavorites（获取收藏列表）、addFavorite（添加收藏）、removeFavorite（移除收藏）、getHistory（获取历史记录）
4. THE StockAPI SHALL 包含贵州茅台 2019-2024 年的模拟财务数据，每年数据包含 revenue（营收）、netProfit（净利润）、roe（净资产收益率）、debtRatio（资产负债率）字段

### 需求 5：全局导航栏组件

**用户故事：** 作为用户，我希望在每个页面都能看到统一的导航栏，以便快速搜索股票和管理登录状态。

#### 验收标准

1. THE AppHeader SHALL 在左侧显示 Logo 文字"财报智读"，中间显示搜索框（占位文字为"输入股票代码或公司名称"），右侧根据登录状态显示"登录/注册"文字按钮或用户头像与名称
2. WHEN 用户在 AppHeader 搜索框中输入股票代码并提交时，THE AppHeader SHALL 使用 Vue Router 导航到 `/stock/{输入的股票代码}` 路径
3. WHEN 用户点击 AppHeader 右侧的"登录/注册"按钮时，THE AppHeader SHALL 调用 UserStore 的 login 方法执行登录操作
4. WHEN 用户已登录时，THE AppHeader SHALL 在右侧显示用户头像和名称，点击后导航到 `/user` 用户中心页

### 需求 6：全局底部组件

**用户故事：** 作为用户，我希望在页面底部看到数据来源说明，以了解数据的可靠性。

#### 验收标准

1. THE AppFooter SHALL 在页面底部居中显示灰色小字"数据来源：Tushare/东方财富"

### 需求 7：首页视图

**用户故事：** 作为用户，我希望在首页看到搜索入口和热门公司推荐，以便快速开始查看财报。

#### 验收标准

1. THE HomeView SHALL 在主视觉区显示大标题"财报智能解读助手"和副标题"AI让财报不再晦涩，轻松看懂公司价值"
2. THE HomeView SHALL 在主视觉区显示一个大型搜索框（占位文字"输入股票代码，如600519"）和蓝色按钮"开始解读→"
3. WHEN 用户在首页搜索框中输入股票代码并点击"开始解读→"按钮时，THE HomeView SHALL 导航到 `/stock/{输入的股票代码}` 路径
4. THE HomeView SHALL 在热门公司推荐区域横向展示 4 张 StockCard 卡片，分别为：贵州茅台（600519，+2.3%）、宁德时代（300750，-0.5%）、比亚迪（002594，+1.2%）、腾讯控股（00700，-0.8%）
5. WHEN 用户点击任意 StockCard 卡片时，THE HomeView SHALL 导航到该公司对应的 `/stock/{股票代码}` 路径

### 需求 8：股票卡片组件

**用户故事：** 作为用户，我希望通过卡片快速了解股票的基本信息和涨跌情况。

#### 验收标准

1. THE StockCard SHALL 通过 defineProps 接收 name（公司名称）、code（股票代码）、change（涨跌幅数值）属性
2. THE StockCard SHALL 显示公司名称、股票代码、涨跌幅百分比和趋势图标（上涨时显示 trending-up 图标，下跌时显示 trending-down 图标）
3. WHEN change 属性值大于 0 时，THE StockCard SHALL 以红色（#E53935）显示涨跌幅文字和趋势图标；WHEN change 属性值小于 0 时，THE StockCard SHALL 以绿色（#10B981）显示涨跌幅文字和趋势图标
4. WHEN 用户点击 StockCard 时，THE StockCard SHALL 通过 defineEmits 触发 click 事件

### 需求 9：财报详情页视图

**用户故事：** 作为用户，我希望查看某只股票的详细财务数据、趋势图表和 AI 解读，以便全面了解公司财务状况。

#### 验收标准

1. THE DetailView SHALL 在导航栏左侧显示返回按钮（← 图标）和 Logo，中间显示"财报智读"和当前股票代码（如"600519.SH"），右侧显示收藏星标图标、"导出报告"按钮（带下载图标）、"加入对比"按钮（蓝色填充，带 git-branch 图标）、"我的"文字链接和用户头像
2. THE DetailView SHALL 在左侧栏显示年份选择器，以垂直列表形式展示 2019-2024 年份，当前选中年份（默认 2024）高亮显示
3. WHEN 用户点击左侧栏中的某个年份时，THE DetailView SHALL 调用 StockStore 的 setYear 方法更新选中年份，并刷新右侧主区的数据展示
4. THE DetailView SHALL 在左侧栏显示"公司基本信息"卡片，包含行业（白酒）、上市日期（2001-08-27）、总市值（2.1 万亿）
5. THE DetailView SHALL 在左侧栏显示关键指标卡片，包含毛利率（31.2%，↑+1.5%）、净利率（747 亿，↑+2.3%）和 ROE（净资产收益率）（32.5%，↑+1.8%）三项指标，每项显示当前值和同比变化幅度（带箭头方向指示）
6. THE DetailView SHALL 在右侧主区顶部显示 Stock Header，左侧为公司名称（20px 粗体）和股票代码（14px 灰色 Roboto Mono 字体），右侧为"加入对比"（蓝色填充按钮）、"导出报告"（描边按钮）和收藏星标按钮组
7. THE DetailView SHALL 在右侧主区提供 Tab 切换功能，包含"盈利能力"、"偿债能力"、"运营能力"、"现金流"四个标签页
8. WHEN 用户切换 Tab 标签页时，THE DetailView SHALL 调用 StockStore 的 setTab 方法更新选中标签页，并刷新图表区域的数据展示
9. THE DetailView SHALL 在右侧主区 Tab 下方展示"营业收入趋势"双折线图表，蓝色折线（#2D6AFF）表示营业收入（亿元），绿色折线（#10B981）表示净利润（亿元），横轴为 2019-2024 年份，每个数据点旁标注数值
10. THE DetailView SHALL 在图表下方展示 AI 解读面板（AIPanel 组件）和详细数据表格
11. WHEN DetailView 组件挂载时，THE DetailView SHALL 根据路由参数 code 调用 StockStore 的 fetchStockData 方法获取股票数据

### 需求 10：ECharts 图表封装组件

**用户故事：** 作为开发者，我希望有一个通用的 ECharts 封装组件，以便在不同页面复用图表功能。

#### 验收标准

1. THE ChartWrapper SHALL 通过 defineProps 接收 option（ECharts 配置对象）和 height（图表高度，默认值 '400px'）属性
2. WHEN option 属性发生变化时，THE ChartWrapper SHALL 使用新的 option 调用 ECharts 实例的 setOption 方法更新图表
3. WHEN 浏览器窗口大小发生变化时，THE ChartWrapper SHALL 调用 ECharts 实例的 resize 方法进行响应式适配
4. WHEN ChartWrapper 组件卸载时，THE ChartWrapper SHALL 调用 ECharts 实例的 dispose 方法释放资源

### 需求 11：AI 解读面板组件

**用户故事：** 作为用户，我希望看到 AI 对财报数据的智能解读，以便快速理解财务指标的含义。

#### 验收标准

1. THE AIPanel SHALL 通过 defineProps 接收 content（AI 解读文本内容）和 loading（加载状态布尔值）属性
2. THE AIPanel SHALL 在标题区域显示机器人图标（bot icon）和标题文字"AI 智能解读"
3. THE AIPanel SHALL 在标题下方显示蓝色提示文字"当前查看：{选中年份}年 {选中标签页名称}"
4. WHILE loading 属性为 true 时，THE AIPanel SHALL 显示加载动画或骨架屏
5. WHEN loading 属性为 false 且 content 属性有值时，THE AIPanel SHALL 以行高 1.7 显示 AI 解读文本内容
6. THE AIPanel SHALL 在底部右对齐显示"重新生成"按钮（带 refresh-cw 图标），WHEN 用户点击该按钮时，THE AIPanel SHALL 通过 defineEmits 触发 regenerate 事件

### 需求 12：组合式函数

**用户故事：** 作为开发者，我希望将数据获取逻辑封装为可复用的组合式函数，以保持组件代码简洁。

#### 验收标准

1. THE useStockData 组合式函数 SHALL 封装获取股票详情和财务数据的逻辑，返回 stockInfo（股票信息）、financialData（财务数据）、loading（加载状态）和 fetchData（获取数据方法）
2. THE useAI 组合式函数 SHALL 封装获取 AI 解读文本的逻辑，返回 aiContent（AI 解读内容）、aiLoading（加载状态）和 fetchAI（获取 AI 解读方法）

### 需求 13：工具函数

**用户故事：** 作为开发者，我希望有统一的格式化工具函数，以便在各组件中一致地展示数字、百分比和日期。

#### 验收标准

1. THE formatNumber 函数 SHALL 将数字格式化为带千分位分隔符的字符串（例如：1234567 格式化为 "1,234,567"）
2. THE formatPercent 函数 SHALL 将小数格式化为百分比字符串（例如：0.312 格式化为 "31.2%"）
3. THE formatDate 函数 SHALL 使用 dayjs 将日期字符串格式化为 "YYYY-MM-DD" 格式

### 需求 14：用户中心页视图

**用户故事：** 作为已登录用户，我希望在用户中心查看个人信息、管理收藏和查看历史查询记录。

#### 验收标准

1. THE UserCenterView SHALL 在导航栏显示三个导航项：首页、对比、我的（当前页高亮蓝色）
2. THE UserCenterView SHALL 在顶部显示用户信息卡片，包含用户头像、用户名和注册时间
3. THE UserCenterView SHALL 显示"我的收藏"区域，以卡片形式展示用户收藏的股票，每张卡片顶部显示公司名称（左）和 X 删除图标（右），中间显示股票代码（灰色 Roboto Mono 字体），底部显示"查看详情 →"蓝色链接
4. WHEN 用户点击收藏卡片中的"查看详情 →"链接时，THE UserCenterView SHALL 导航到该股票的 `/stock/{股票代码}` 详情页
5. WHEN 用户点击收藏卡片的 X 删除图标时，THE UserCenterView SHALL 调用 UserStore 的 removeFavorite 方法移除该收藏
6. THE UserCenterView SHALL 显示"历史查询"区域，以表格形式展示用户的历史查询记录，表格列为：查询时间、股票名称、股票代码、操作（查看详情链接）
7. THE UserCenterView SHALL 在底部显示数据来源说明文字

### 需求 15：全局样式与响应式设计

**用户故事：** 作为用户，我希望应用具有统一的视觉风格和良好的响应式体验，以便在不同设备上舒适使用。

#### 验收标准

1. THE App SHALL 在 styles/index.scss 中定义 CSS 变量，包含主色调（#2D6AFF）、涨幅红色（#E53935）、跌幅绿色（#10B981）、背景灰（#F5F7FA）、文字黑（#111111）、文字灰（#999999、#666666）、边框色（#F0F0F0、#E8E8E8、#DDDDDD）等设计令牌
2. THE App SHALL 在 styles/index.scss 中包含 CSS 重置样式，统一不同浏览器的默认样式
3. THE App SHALL 定义通用卡片样式类，包含圆角、阴影和内边距
4. THE App SHALL 通过媒体查询实现响应式布局，在移动端（屏幕宽度小于 768px）时将多列布局调整为单列布局

### 需求 16：应用入口与整体布局

**用户故事：** 作为开发者，我希望应用有清晰的入口文件和整体布局结构，以便正确初始化所有插件和全局配置。

#### 验收标准

1. THE main.js SHALL 创建 Vue 应用实例，并依次注册 Pinia、Vue Router 和 Element Plus 插件，最后挂载到 `#app` 元素
2. THE main.js SHALL 导入全局样式文件 styles/index.scss
3. THE App.vue SHALL 使用 AppHeader 和 AppFooter 组件包裹 `<router-view>`，形成统一的页面布局结构
