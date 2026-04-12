# 需求文档

## 简介

本需求文档描述财报智能解读助手的四大功能扩展：登录页、智能对比页、搜索结果页和 Spring Boot 后端服务。登录页提供带几何角色动画的用户认证界面；智能对比页支持两家公司的财务指标对比与雷达图可视化；搜索结果页展示股票搜索匹配结果；Spring Boot 后端提供完整的 RESTful API 服务，包含用户认证、股票数据、AI 解读和对比分析等接口。

## 术语表

- **App**: 财报智能解读助手前端应用，基于 Vue 3 构建的单页应用程序
- **LoginView**: 登录页视图组件，包含左侧几何角色动画区和右侧登录/注册表单
- **CompareView**: 智能对比页视图组件，支持两家公司的财务指标对比分析
- **SearchResultsView**: 搜索结果页视图组件，展示股票搜索匹配结果列表
- **GeometricCharacter**: 几何角色，登录页左侧的动画角色元素，包含紫色长方形、黑色长方形、橙色半圆和黄色圆角矩形四种形态
- **CompareStore**: 对比状态仓库，管理对比页的公司选择、指标数据和 AI 分析结果
- **CompareAPI**: 对比相关前端 API 模块，提供对比数据获取接口
- **AuthAPI**: 认证相关前端 API 模块，提供登录和注册接口
- **Backend**: Spring Boot 3.2.5 后端服务，提供 RESTful API
- **UserController**: 后端用户控制器，处理登录、注册和用户信息请求
- **StockController**: 后端股票控制器，处理股票列表、详情和财务数据请求
- **AIController**: 后端 AI 控制器，处理 AI 解读请求
- **CompareController**: 后端对比控制器，处理公司对比分析请求
- **JWT**: JSON Web Token，用于后端用户认证的令牌机制
- **RadarChart**: 雷达图，ECharts 雷达图组件，展示五维度对比分析
- **AppHeader**: 全局顶部导航栏组件（已有），在对比页和搜索结果页中复用
- **Router**: Vue Router 4 路由管理器（已有），需扩展新路由
- **UserStore**: 用户状态仓库（已有），需扩展支持 JWT 令牌存储
- **StockStore**: 股票状态仓库（已有）
- **APIClient**: 基于 Axios 封装的 HTTP 请求客户端（已有）

## 需求

### 需求 1：登录页布局与样式

**用户故事：** 作为用户，我希望看到一个美观的登录页面，以获得良好的第一印象和使用体验。

#### 验收标准

1. THE LoginView SHALL 采用左右分栏布局，设计基准尺寸为桌面端 1440px × 900px
2. THE LoginView SHALL 在左侧区域使用从 #F5F7FA 到 #E5E7EB 的渐变灰色背景
3. THE LoginView SHALL 在左侧区域展示 4 个 GeometricCharacter，分别为紫色长方形、黑色长方形、橙色半圆和黄色圆角矩形，每个角色包含"眼睛"和"嘴巴"视觉元素
4. THE LoginView SHALL 在右侧区域垂直居中显示宽度为 400px 的登录表单区域
5. THE LoginView SHALL 在登录表单顶部显示标题"欢迎回来"和副标题"登录后查看您的财报分析与收藏"
6. THE LoginView SHALL 将输入框高度设为 48px、圆角设为 12px、边框颜色设为 #E5E7EB，聚焦时边框颜色变为 #2D6AFF

### 需求 2：登录表单功能

**用户故事：** 作为用户，我希望通过表单输入账号密码进行登录或注册，以访问个性化功能。

#### 验收标准

1. THE LoginView SHALL 在表单顶部提供"登录"和"注册"两个 Tab 切换选项
2. THE LoginView SHALL 在账号输入框左侧显示用户图标前缀，在密码输入框左侧显示锁图标前缀
3. THE LoginView SHALL 在密码输入框右侧提供眼睛图标按钮，WHEN 用户点击该按钮时，THE LoginView SHALL 在明文和密文显示模式之间切换
4. THE LoginView SHALL 在登录 Tab 下显示"记住我30天"复选框
5. THE LoginView SHALL 显示登录按钮，按钮背景色为 #2D6AFF，圆角为 40px
6. WHEN 用户提交登录表单且账号或密码为空时，THE LoginView SHALL 在错误提示区域显示相应的校验错误信息
7. THE LoginView SHALL 在表单底部显示"还没有账号？立即注册"链接，WHEN 用户点击该链接时，THE LoginView SHALL 切换到注册 Tab
8. WHEN 用户提交登录表单且凭证有效时，THE LoginView SHALL 将 JWT 令牌存储到本地，更新 UserStore 登录状态，并导航到首页

### 需求 3：登录页几何角色动画

**用户故事：** 作为用户，我希望登录页有趣味性的动画交互，以提升使用愉悦感。

#### 验收标准

1. THE LoginView SHALL 在代码中以注释形式标注以下动画交互的实现位置和逻辑说明：鼠标移动时眼睛跟随效果、输入账号时角色打字状态、输入密码时角色遮眼动作、登录成功时 confetti 彩带效果、登录失败时角色沮丧表情
2. THE GeometricCharacter SHALL 使用 CSS 绘制基本形态（紫色长方形、黑色长方形、橙色半圆、黄色圆角矩形），每个角色包含两个圆形"眼睛"元素和一个"嘴巴"元素

### 需求 4：登录页路由配置

**用户故事：** 作为用户，我希望通过 URL 直接访问登录页，并在登录后被正确重定向。

#### 验收标准

1. THE Router SHALL 配置路径 `/login` 映射到 LoginView 组件
2. THE LoginView SHALL 采用独立布局，不显示 AppHeader 和 AppFooter 组件
3. WHEN 已登录用户访问 `/login` 路径时，THE Router SHALL 重定向到首页 `/`
4. WHEN 未登录用户访问需要认证的页面时，THE Router SHALL 重定向到 `/login` 路径

### 需求 5：智能对比页公司选择

**用户故事：** 作为用户，我希望选择两家公司进行财务对比，以便分析不同公司的优劣势。

#### 验收标准

1. THE CompareView SHALL 在顶部复用 AppHeader 导航栏组件
2. THE CompareView SHALL 显示两个支持搜索功能的下拉选择框，用于选择待对比的两家公司
3. THE CompareView SHALL 将两个下拉选择框的默认值分别设为贵州茅台和五粮液
4. THE CompareView SHALL 在两个下拉选择框中间显示"⇄"交换按钮，WHEN 用户点击该按钮时，THE CompareView SHALL 交换左右两个选择框中的公司
5. WHEN 用户更改任一下拉选择框的选项时，THE CompareView SHALL 重新加载对比数据并刷新页面展示

### 需求 6：智能对比页指标卡片

**用户故事：** 作为用户，我希望直观地看到两家公司的核心财务指标对比，以快速了解差异。

#### 验收标准

1. THE CompareView SHALL 以左右两列布局展示两家公司的核心财务指标卡片
2. THE CompareView SHALL 展示以下六项核心财务指标：营业收入、净利润、ROE（净资产收益率）、资产负债率、营收增长率、净利润增长率
3. THE CompareView SHALL 在每项指标旁显示环比变化箭头，上涨时显示向上箭头（红色），下跌时显示向下箭头（绿色）

### 需求 7：智能对比页雷达图与 AI 分析

**用户故事：** 作为用户，我希望通过雷达图和 AI 分析文本全面了解两家公司的综合能力对比。

#### 验收标准

1. THE CompareView SHALL 使用 ECharts 雷达图展示两家公司在五个维度上的对比：盈利能力、偿债能力、运营能力、成长能力、现金流
2. THE CompareView SHALL 在雷达图中以不同颜色区分两家公司的数据区域
3. THE CompareView SHALL 在雷达图下方显示 AI 对比分析文本区域
4. THE CompareView SHALL 在 AI 对比分析区域提供"重新生成"按钮，WHEN 用户点击该按钮时，THE CompareView SHALL 重新请求 AI 对比分析内容

### 需求 8：对比页状态管理与 API

**用户故事：** 作为开发者，我希望对比页有独立的状态管理和 API 模块，以保持代码结构清晰。

#### 验收标准

1. THE CompareStore SHALL 管理以下状态：companyA（左侧公司对象）、companyB（右侧公司对象）、companyAData（左侧公司财务数据）、companyBData（右侧公司财务数据）、radarData（雷达图数据）、aiAnalysis（AI 对比分析文本）、loading（加载状态）
2. THE CompareStore SHALL 提供以下操作方法：fetchCompareData（获取对比数据）、swapCompanies（交换两家公司）、setCompanyA（设置左侧公司）、setCompanyB（设置右侧公司）
3. THE CompareAPI SHALL 提供以下 Mock 接口：getCompareData（获取两家公司对比数据）、getRadarData（获取雷达图数据）、getAICompareAnalysis（获取 AI 对比分析文本）
4. THE CompareAPI SHALL 包含贵州茅台和五粮液的 Mock 对比数据，包含六项核心财务指标和五维度雷达图评分

### 需求 9：对比页路由配置

**用户故事：** 作为用户，我希望通过 URL 直接访问对比页面。

#### 验收标准

1. THE Router SHALL 配置路径 `/compare` 映射到 CompareView 组件

### 需求 10：搜索结果页展示

**用户故事：** 作为用户，我希望搜索股票后看到匹配的结果列表，以便选择感兴趣的公司查看详情。

#### 验收标准

1. THE SearchResultsView SHALL 在顶部复用 AppHeader 导航栏组件，搜索框中预填当前搜索关键词
2. THE SearchResultsView SHALL 在搜索框下方显示结果标题和匹配数量（如"搜索结果：共 N 条"）
3. THE SearchResultsView SHALL 以每行 2 个的网格布局展示搜索结果卡片，每张卡片包含公司名称、股票代码、涨跌幅和"查看详情"按钮
4. WHEN 用户点击搜索结果卡片中的"查看详情"按钮时，THE SearchResultsView SHALL 导航到该公司的 `/stock/{股票代码}` 详情页
5. WHEN 搜索结果为空时，THE SearchResultsView SHALL 显示无结果状态提示

### 需求 11：搜索结果页路由与数据

**用户故事：** 作为开发者，我希望搜索结果页通过路由参数接收搜索关键词，并提供 Mock 搜索数据。

#### 验收标准

1. THE Router SHALL 配置路径 `/search` 映射到 SearchResultsView 组件，通过 query 参数 `q` 接收搜索关键词
2. WHEN SearchResultsView 组件挂载时，THE SearchResultsView SHALL 根据路由 query 参数 `q` 的值执行搜索并展示结果
3. THE SearchResultsView SHALL 使用 Mock 搜索结果数据，包含公司名称、股票代码和涨跌幅信息


### 需求 12：Spring Boot 后端项目初始化

**用户故事：** 作为开发者，我希望后端项目具备完整的构建配置和依赖管理，以便能够正常启动和运行。

#### 验收标准

1. THE Backend SHALL 使用 Spring Boot 3.2.5 框架，并在 pom.xml 中声明以下核心依赖：MyBatis-Plus 3.5.5、MySQL Connector 8.0、Spring Data Redis、Spring Security、Knife4j（API 文档）、Lombok、Hutool、OkHttp
2. THE Backend SHALL 在 application.yml 中配置 MySQL 数据库连接、Redis 连接、JWT 密钥和过期时间、服务端口等参数
3. THE Backend SHALL 遵循以下包结构：controller/、service/、mapper/、entity/、config/、interceptor/、common/、util/ 目录

### 需求 13：后端实体类定义

**用户故事：** 作为开发者，我希望有清晰的实体类定义，以便正确映射数据库表结构。

#### 验收标准

1. THE Backend SHALL 定义 User 实体类，包含 id（主键）、username（用户名）、password（BCrypt 加密密码）、nickname（昵称）、avatar（头像 URL）、createTime（创建时间）、updateTime（更新时间）字段
2. THE Backend SHALL 定义 Favorite 实体类，包含 id（主键）、userId（用户 ID）、stockCode（股票代码）、stockName（公司名称）、createTime（创建时间）字段
3. THE Backend SHALL 定义 SearchHistory 实体类，包含 id（主键）、userId（用户 ID）、keyword（搜索关键词）、stockCode（股票代码）、stockName（公司名称）、createTime（创建时间）字段
4. THE Backend SHALL 定义 StockBasic 实体类，包含 id（主键）、code（股票代码）、name（公司名称）、industry（行业）、listingDate（上市日期）、marketCap（总市值）字段

### 需求 14：后端用户认证

**用户故事：** 作为用户，我希望通过安全的认证机制登录系统，以保护我的个人数据。

#### 验收标准

1. THE UserController SHALL 提供 POST `/api/user/register` 接口，接收 username 和 password 参数，对密码进行 BCrypt 加密后存储
2. THE UserController SHALL 提供 POST `/api/user/login` 接口，接收 username 和 password 参数，验证成功后返回 JWT 令牌
3. THE UserController SHALL 提供 GET `/api/user/info` 接口，根据 JWT 令牌返回当前登录用户的信息
4. THE Backend SHALL 实现 JWT 认证拦截器，对除登录和注册以外的 API 请求验证 JWT 令牌的有效性
5. IF JWT 令牌无效或已过期，THEN THE Backend SHALL 返回 HTTP 401 状态码和错误信息
6. THE Backend SHALL 使用 BCrypt 算法对用户密码进行加密存储，登录时使用 BCrypt 验证密码

### 需求 15：后端股票数据接口

**用户故事：** 作为前端应用，我希望通过 RESTful API 获取股票列表、详情和财务数据。

#### 验收标准

1. THE StockController SHALL 提供 GET `/api/stock/list` 接口，返回股票列表数据
2. THE StockController SHALL 提供 GET `/api/stock/detail/{code}` 接口，根据股票代码返回股票详情数据
3. THE StockController SHALL 提供 GET `/api/stock/financial/{code}` 接口，接收 year 查询参数，返回指定年份的财务数据
4. THE StockController SHALL 提供 GET `/api/stock/search` 接口，接收 keyword 查询参数，返回匹配的股票搜索结果列表
5. THE Backend SHALL 提供 Mock 财务数据，包含贵州茅台和五粮液的多年财务指标

### 需求 16：后端 AI 解读接口

**用户故事：** 作为前端应用，我希望通过 API 获取 AI 对财报的智能解读文本。

#### 验收标准

1. THE AIController SHALL 提供 POST `/api/ai/interpret` 接口，接收 stockCode 和 year 参数，返回 AI 解读文本
2. THE AIController SHALL 使用 Mock 数据返回预设的 AI 解读文本内容

### 需求 17：后端对比分析接口

**用户故事：** 作为前端应用，我希望通过 API 获取两家公司的对比分析数据。

#### 验收标准

1. THE CompareController SHALL 提供 POST `/api/compare/analyze` 接口，接收 codeA 和 codeB 两个股票代码参数，返回两家公司的核心财务指标对比数据
2. THE CompareController SHALL 提供 POST `/api/compare/radar` 接口，接收 codeA 和 codeB 两个股票代码参数，返回五维度雷达图评分数据
3. THE CompareController SHALL 提供 POST `/api/compare/ai-analysis` 接口，接收 codeA 和 codeB 两个股票代码参数，返回 AI 对比分析文本

### 需求 18：后端跨域与全局异常处理

**用户故事：** 作为开发者，我希望后端正确处理跨域请求和全局异常，以保证前后端联调顺畅。

#### 验收标准

1. THE Backend SHALL 配置 CORS 跨域策略，允许前端开发服务器（localhost:5173）的请求访问
2. THE Backend SHALL 实现全局异常处理器，捕获所有未处理的异常并返回统一格式的 JSON 错误响应，包含 code（错误码）、message（错误信息）和 data（数据）字段
3. IF 请求参数校验失败，THEN THE Backend SHALL 返回 HTTP 400 状态码和具体的校验错误信息
4. IF 请求的资源不存在，THEN THE Backend SHALL 返回 HTTP 404 状态码和"资源不存在"错误信息

### 需求 19：后端收藏与搜索历史接口

**用户故事：** 作为已登录用户，我希望通过 API 管理我的收藏和查看搜索历史。

#### 验收标准

1. THE UserController SHALL 提供 POST `/api/user/favorite` 接口，接收 stockCode 和 stockName 参数，将股票添加到当前用户的收藏列表
2. THE UserController SHALL 提供 DELETE `/api/user/favorite/{stockCode}` 接口，从当前用户的收藏列表中移除指定股票
3. THE UserController SHALL 提供 GET `/api/user/favorites` 接口，返回当前用户的收藏列表
4. THE UserController SHALL 提供 GET `/api/user/history` 接口，返回当前用户的搜索历史记录
5. WHEN 用户执行搜索操作时，THE Backend SHALL 自动记录搜索历史到 SearchHistory 表

### 需求 20：前端认证 API 模块与 UserStore 扩展

**用户故事：** 作为开发者，我希望前端有独立的认证 API 模块，并扩展现有 UserStore 支持 JWT 认证流程。

#### 验收标准

1. THE AuthAPI SHALL 提供以下接口：login（登录，发送用户名和密码，返回 JWT 令牌）、register（注册，发送用户名和密码）、getUserInfo（获取当前用户信息）
2. THE UserStore SHALL 扩展支持 token 状态字段，用于存储 JWT 令牌
3. WHEN 用户登录成功时，THE UserStore SHALL 将 JWT 令牌存储到 localStorage 并更新 token 状态
4. WHEN 用户登出时，THE UserStore SHALL 清除 localStorage 中的 JWT 令牌并重置 token 状态
5. THE APIClient SHALL 在请求拦截器中从 UserStore 读取 token 并添加到 Authorization 请求头

### 需求 21：后端统一响应格式

**用户故事：** 作为前端开发者，我希望后端 API 返回统一格式的响应数据，以便前端统一处理。

#### 验收标准

1. THE Backend SHALL 定义统一响应包装类 Result，包含 code（状态码，200 表示成功）、message（提示信息）和 data（响应数据）三个字段
2. THE Backend SHALL 对所有成功响应使用 Result 包装，code 设为 200，message 设为"success"
3. THE Backend SHALL 对所有错误响应使用 Result 包装，code 设为对应的错误码，message 设为具体的错误描述
