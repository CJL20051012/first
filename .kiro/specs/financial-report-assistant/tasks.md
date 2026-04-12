# 实现计划：财报智能解读助手

## 概述

基于 Vue 3 + Vite + Pinia + Vue Router + Element Plus + ECharts 构建财报智能解读助手前端应用。按照分层架构，从项目脚手架、数据层、状态层、组件层到视图层逐步实现，每一步都在前一步基础上递增构建，确保无孤立代码。

## 任务

- [x] 1. 项目初始化与基础配置
  - [x] 1.1 创建 Vite + Vue 3 项目脚手架
    - 配置 vite.config.js：Vue 插件、Element Plus 自动导入、`@` 路径别名
    - 配置 package.json：声明 vue 3、vue-router 4、pinia、element-plus、echarts、axios、dayjs 依赖，提供 dev/build/preview 脚本
    - 创建 .env.development 文件，定义 VITE_API_BASE_URL=http://localhost:8080/api
    - 创建目录结构：src/api/、src/assets/、src/components/、src/composables/、src/router/、src/stores/、src/styles/、src/utils/、src/views/
    - _需求：1.1, 1.2, 1.3, 1.4_

  - [x] 1.2 创建全局样式文件 src/styles/index.scss
    - 定义完整设计令牌 CSS 变量：--color-primary (#2D6AFF)、--color-up (#E53935)、--color-down (#10B981)、--color-bg (#F5F7FA)、--color-text-primary (#111111)、--color-text-secondary (#666666)、--color-text-tertiary (#999999)、--color-border-light (#F0F0F0)、--color-border (#E8E8E8)、--color-border-dark (#DDDDDD)
    - 包含 CSS 重置样式
    - 定义通用卡片样式类（圆角、阴影、内边距）
    - 添加媒体查询响应式布局（768px 断点，多列转单列）
    - _需求：15.1, 15.2, 15.3, 15.4_

  - [x] 1.3 创建应用入口 main.js 和 App.vue
    - main.js：创建 Vue 实例，注册 Pinia、Vue Router、Element Plus，导入全局样式，挂载到 #app
    - App.vue：使用 AppHeader + router-view + AppFooter 布局结构（先用占位组件）
    - _需求：16.1, 16.2, 16.3_

- [x] 2. 工具函数与 Mock 数据层
  - [x] 2.1 实现工具函数 src/utils/format.js
    - formatNumber：数字千分位格式化（1234567 → "1,234,567"）
    - formatPercent：小数转百分比字符串（0.312 → "31.2%"）
    - formatDate：使用 dayjs 格式化为 "YYYY-MM-DD"
    - _需求：13.1, 13.2, 13.3_

  - [x] 2.2 编写工具函数属性测试
    - **属性 9：formatNumber 千分位格式化 round-trip**
    - **验证需求：13.1**

  - [x] 2.3 编写工具函数属性测试
    - **属性 10：formatPercent 百分比格式化 round-trip**
    - **验证需求：13.2**

  - [x] 2.4 编写工具函数属性测试
    - **属性 11：formatDate 输出格式验证**
    - **验证需求：13.3**

  - [x] 2.5 创建 Mock 数据 src/api/mock.js
    - 包含贵州茅台 2019-2024 年完整财务数据，使用更新后的精确数值：
      - 2019: revenue 854, netProfit 412
      - 2020: revenue 950, netProfit 467
      - 2021: revenue 1062, netProfit 525
      - 2022: revenue 1076, netProfit 524
      - 2023: revenue 1275, netProfit 627
      - 2024: revenue 1505, netProfit 747
    - 包含股票列表 Mock 数据（贵州茅台 600519 +2.3%、宁德时代 300750 -0.5%、比亚迪 002594 +1.2%、腾讯控股 00700 -0.8%），每张卡片含精确涨跌幅和趋势图标方向
    - 包含用户信息、收藏列表 Mock 数据
    - 包含历史查询 Mock 数据（表格形式）：2026-03-25 14:30 贵州茅台 600519、2026-03-24 10:15 宁德时代 300750、2026-03-23 16:42 比亚迪 002594、2026-03-22 09:08 腾讯控股 00700
    - 定义 StockDetail 接口包含 listingDate 字段（如 "2001-08-27"）
    - _需求：4.4, 9.4, 14.6_

  - [x] 2.6 编写 Mock 数据属性测试
    - **属性 4：Mock 数据完整性**
    - **验证需求：4.4**

  - [x] 2.7 创建 API 封装层
    - src/api/client.js：Axios 实例，配置 baseURL、请求拦截器（Authorization）、响应拦截器（错误处理）
    - src/api/stock.js：getStockList、getStockDetail（返回含 listingDate 的 StockDetail）、getFinancialData、getAIInterpretation（返回 Mock 数据）
    - src/api/user.js：login、getFavorites、addFavorite、removeFavorite、getHistory（返回 Mock 数据）
    - _需求：4.1, 4.2, 4.3_

- [x] 3. 状态管理层
  - [x] 3.1 实现 UserStore (src/stores/user.js)
    - 状态：isLoggedIn、userInfo、favorites、history
    - 操作：login、logout、addFavorite（去重）、removeFavorite、addHistory
    - _需求：3.1, 3.2_

  - [x] 3.2 编写 UserStore 属性测试
    - **属性 2：UserStore 操作一致性**
    - **验证需求：3.2**

  - [x] 3.3 实现 StockStore (src/stores/stock.js)
    - 状态：currentStock、financialData、selectedYear（默认 2024）、selectedTab（默认 'profitability'）
    - 操作：fetchStockData、setYear、setTab
    - _需求：3.3, 3.4_

  - [x] 3.4 编写 StockStore 属性测试
    - **属性 3：Store setter 一致性**
    - **验证需求：3.4**

- [x] 4. 检查点 - 确保数据层和状态层正常
  - 确保所有测试通过，如有问题请向用户确认。

- [x] 5. 路由配置
  - [x] 5.1 实现路由配置 src/router/index.js
    - 路由表：/ → HomeView、/stock/:code → DetailView、/user → UserCenterView（meta: requiresAuth）
    - scrollBehavior：() => ({ top: 0 })
    - beforeEach 守卫：检查 requiresAuth && !isLoggedIn → 重定向 /
    - _需求：2.1, 2.2, 2.3_

  - [x] 5.2 编写路由守卫属性测试
    - **属性 1：路由守卫正确拦截未登录用户**
    - **验证需求：2.2**

- [x] 6. 组合式函数
  - [x] 6.1 实现 useStockData (src/composables/useStockData.js)
    - 封装 StockAPI 调用，返回 stockInfo、financialData、loading、fetchData
    - _需求：12.1_

  - [x] 6.2 实现 useAI (src/composables/useAI.js)
    - 封装 AI 解读获取逻辑，返回 aiContent、aiLoading、fetchAI
    - _需求：12.2_

- [x] 7. 基础 UI 组件
  - [x] 7.1 实现 AppHeader 组件 (src/components/AppHeader.vue)
    - 左侧 Logo "财报智读"，中间搜索框（占位文字"输入股票代码或公司名称"），右侧登录状态
    - 搜索提交 → router.push('/stock/${code}')
    - 登录按钮 → userStore.login()
    - 已登录显示头像和名称，点击 → router.push('/user')
    - _需求：5.1, 5.2, 5.3, 5.4_

  - [x] 7.2 编写搜索导航属性测试
    - **属性 5：搜索导航正确性**
    - **验证需求：5.2**

  - [x] 7.3 实现 AppFooter 组件 (src/components/AppFooter.vue)
    - 居中显示灰色小字"数据来源：Tushare/东方财富"
    - _需求：6.1_

  - [x] 7.4 实现 StockCard 组件 (src/components/StockCard.vue)
    - Props：name、code、change
    - 显示公司名称、股票代码、涨跌幅百分比
    - 显示趋势图标：change > 0 时 trending-up 图标，change < 0 时 trending-down 图标
    - change > 0 红色（#E53935），change < 0 绿色（#10B981）
    - 点击触发 click 事件
    - _需求：8.1, 8.2, 8.3, 8.4_

  - [x] 7.5 编写 StockCard 属性测试
    - **属性 6：StockCard 渲染完整性**
    - **验证需求：8.1, 8.2**

  - [x] 7.6 编写 StockCard 涨跌幅颜色属性测试
    - **属性 7：StockCard 涨跌幅颜色规则**
    - **验证需求：8.3**

  - [x] 7.7 实现 ChartWrapper 组件 (src/components/ChartWrapper.vue)
    - Props：option（ECharts 配置）、height（默认 '400px'）
    - watch option → chart.setOption(option)
    - window resize → chart.resize()
    - onUnmounted → chart.dispose()
    - _需求：10.1, 10.2, 10.3, 10.4_

  - [x] 7.8 实现 AIPanel 组件 (src/components/AIPanel.vue)
    - Props：content、loading
    - 标题区域：机器人图标（bot icon）+ 标题文字"AI 智能解读"
    - 标题下方蓝色提示文字："当前查看：{选中年份}年 {选中标签页名称}"
    - loading=true 显示加载动画/骨架屏
    - loading=false 且 content 有值时以行高 1.7 显示文本
    - 底部右对齐"重新生成"按钮（带 refresh-cw 图标），触发 regenerate 事件
    - _需求：11.1, 11.2, 11.3, 11.4, 11.5, 11.6_

  - [x] 7.9 编写 AIPanel 属性测试
    - **属性 8：AIPanel 状态渲染一致性**
    - **验证需求：11.4, 11.5**

- [x] 8. 检查点 - 确保组件层正常
  - 确保所有测试通过，如有问题请向用户确认。

- [x] 9. 视图页面
  - [x] 9.1 实现 HomeView (src/views/HomeView.vue)
    - 主视觉区：大标题"财报智能解读助手" + 副标题"AI让财报不再晦涩，轻松看懂公司价值" + 搜索框 + "开始解读→"按钮
    - 热门推荐区：4 张 StockCard（贵州茅台 600519 +2.3%、宁德时代 300750 -0.5%、比亚迪 002594 +1.2%、腾讯控股 00700 -0.8%），每张卡片含精确涨跌幅和趋势图标（trending-up/trending-down）
    - 搜索提交 → router.push('/stock/${code}')
    - StockCard 点击 → router.push('/stock/${card.code}')
    - _需求：7.1, 7.2, 7.3, 7.4, 7.5_

  - [x] 9.2 实现 DetailView (src/views/DetailView.vue)
    - 导航栏：左侧返回按钮（← 图标）+ Logo，中间"财报智读"+ 股票代码（如"600519.SH"），右侧收藏星标图标、"导出报告"按钮（带下载图标）、"加入对比"按钮（蓝色填充，带 git-branch 图标）、"我的"文字链接、用户头像
    - 左侧栏：年份选择器（2019-2024，默认 2024 高亮）
    - 左侧栏：公司基本信息卡片（行业：白酒、上市日期：2001-08-27、总市值：2.1 万亿）
    - 左侧栏：关键指标卡片（毛利率 31.2% ↑+1.5%、净利率 747 亿 ↑+2.3%、ROE 32.5% ↑+1.8%），每项显示当前值和同比变化幅度（带箭头方向指示）
    - 右侧主区 Stock Header：左侧公司名称（20px 粗体）+ 股票代码（14px 灰色 Roboto Mono 字体），右侧按钮组（加入对比蓝色填充、导出报告描边、收藏星标）
    - Tab 切换：盈利能力/偿债能力/运营能力/现金流（注意"运营能力"非"营运能力"）
    - 图表区域："营业收入趋势"双折线图，蓝色折线（#2D6AFF）= 营业收入（亿元），绿色折线（#10B981）= 净利润（亿元），横轴 2019-2024，每个数据点旁标注数值
    - AI 解读面板（AIPanel 组件）+ 数据表格
    - onMounted → stockStore.fetchStockData(route.params.code)
    - 年份点击 → stockStore.setYear(year)
    - Tab 切换 → stockStore.setTab(tab)
    - _需求：9.1, 9.2, 9.3, 9.4, 9.5, 9.6, 9.7, 9.8, 9.9, 9.10, 9.11_

  - [x] 9.3 实现 UserCenterView (src/views/UserCenterView.vue)
    - 导航栏：首页、对比、我的（当前页高亮蓝色）三个导航项
    - 用户信息卡片：头像 + 用户名 + 注册时间
    - 我的收藏区域：卡片形式展示，每张卡片顶部公司名称（左）+ X 删除图标（右），中间股票代码（灰色 Roboto Mono 字体），底部"查看详情 →"蓝色链接
    - 点击"查看详情 →"导航到 /stock/{股票代码}
    - 点击 X 删除图标调用 userStore.removeFavorite
    - 历史查询区域：表格形式展示，列为查询时间、股票名称、股票代码、操作（查看详情链接）
    - Mock 历史数据：2026-03-25 14:30 贵州茅台 600519、2026-03-24 10:15 宁德时代 300750、2026-03-23 16:42 比亚迪 002594、2026-03-22 09:08 腾讯控股 00700
    - 底部数据来源说明
    - _需求：14.1, 14.2, 14.3, 14.4, 14.5, 14.6, 14.7_

- [x] 10. 整合与完善
  - [x] 10.1 更新 App.vue 使用真实的 AppHeader 和 AppFooter 组件
    - 替换占位组件为实际的 AppHeader 和 AppFooter
    - 确保整体布局结构正确
    - _需求：16.3_

  - [x] 10.2 配置 Vitest 测试环境
    - 创建 vitest.config.js，配置 jsdom 环境和 setup 文件
    - 安装 vitest、@vue/test-utils、fast-check 开发依赖
    - 创建 src/test/setup.js 测试初始化文件
    - _需求：设计文档测试策略_

- [x] 11. 最终检查点 - 确保所有测试通过
  - 确保所有测试通过，如有问题请向用户确认。

## 备注

- 标记 `*` 的子任务为可选任务，可跳过以加速 MVP 开发
- 每个任务引用了具体的需求编号，确保需求可追溯
- 检查点任务用于阶段性验证，确保增量开发的正确性
- 属性测试使用 fast-check 库验证通用正确性属性
- 单元测试验证具体示例和边界情况
