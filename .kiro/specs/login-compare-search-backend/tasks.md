# 实现计划：登录页、智能对比页、搜索结果页与 Spring Boot 后端

## 概述

在现有 Vue 3 前端项目基础上，新增登录页（含几何角色）、智能对比页（双公司对比与雷达图）、搜索结果页，并构建完整的 Spring Boot 后端服务。按照前端状态/API层 → 组件层 → 视图层 → 后端项目 → 后端业务层的顺序递增构建，确保每一步都在前一步基础上集成。

## 任务

- [x] 1. 前端 API 模块与状态管理扩展
  - [x] 1.1 创建认证 API 模块 `src/api/auth.js`
    - 实现 login(username, password)、register(username, password)、getUserInfo() 三个接口函数
    - 使用现有 apiClient 发送请求到 /user/login、/user/register、/user/info
    - _需求：20.1_

  - [x] 1.2 创建对比 API 模块 `src/api/compare.js`
    - 实现 getCompareData(codeA, codeB)、getRadarData(codeA, codeB)、getAICompareAnalysis(codeA, codeB)
    - 使用现有 apiClient 发送 POST 请求到 /compare/analyze、/compare/radar、/compare/ai-analysis
    - 在 `src/api/mock.js` 中添加贵州茅台 vs 五粮液的 Mock 对比数据（六项财务指标、五维度雷达图评分、AI 分析文本）
    - 当后端未就绪时，compare.js 内部先返回 Mock 数据
    - _需求：8.3, 8.4_

  - [x] 1.3 扩展 UserStore 支持 JWT 令牌 (`src/stores/user.js`)
    - 新增 token 状态字段，初始值从 localStorage.getItem('token') 读取
    - 修改 login action：接收 username/password 参数，调用 AuthAPI.login，存储 token 到 localStorage 并更新状态
    - 修改 logout action：清除 localStorage 中的 token 并重置 token 状态
    - 保持现有 addFavorite、removeFavorite、addHistory 不变
    - _需求：20.2, 20.3, 20.4_

  - [x] 1.4 编写 UserStore JWT 令牌属性测试 (`src/stores/__tests__/user.test.js`)
    - **属性 4：登录/登出令牌 round-trip**
    - **验证需求：2.8, 20.3, 20.4**

  - [x] 1.5 更新 APIClient 请求拦截器 (`src/api/client.js`)
    - 修改请求拦截器：从 UserStore 读取 token（而非直接读 localStorage），添加到 Authorization 请求头
    - 修改响应拦截器：401 时清除 token 并重定向到 /login（而非 /）
    - _需求：20.5_

  - [x] 1.6 编写 APIClient 令牌注入属性测试 (`src/api/__tests__/client.test.js`)
    - **属性 22：APIClient 令牌注入**
    - **验证需求：20.5**

  - [x] 1.7 创建 CompareStore (`src/stores/compare.js`)
    - 状态：companyA（默认贵州茅台）、companyB（默认五粮液）、companyAData、companyBData、radarData、aiAnalysis、loading
    - 操作：fetchCompareData、swapCompanies、setCompanyA、setCompanyB
    - fetchCompareData 调用 CompareAPI 获取数据并更新状态
    - _需求：8.1, 8.2_

  - [x] 1.8 编写 CompareStore 交换属性测试 (`src/stores/__tests__/compare.test.js`)
    - **属性 6：CompareStore 交换 round-trip**
    - **验证需求：5.4, 8.2**

- [x] 2. 路由配置更新与 App.vue 条件布局
  - [x] 2.1 更新路由配置 (`src/router/index.js`)
    - 新增路由：/login → LoginView（meta: { layout: 'blank' }）、/compare → CompareView、/search → SearchResultsView
    - 更新路由守卫：未登录访问 requiresAuth 页面重定向到 /login；已登录访问 /login 重定向到 /
    - _需求：4.1, 4.3, 4.4, 9.1, 11.1_

  - [x] 2.2 编写路由守卫认证属性测试 (`src/router/__tests__/index.test.js`)
    - **属性 1：路由守卫认证正确性**
    - **验证需求：4.3, 4.4**

  - [x] 2.3 更新 App.vue 条件布局
    - 使用 useRoute() 判断当前路由 name 是否为 'Login'
    - 登录页不显示 AppHeader 和 AppFooter
    - 其他页面保持现有布局
    - _需求：4.2_

- [x] 3. 检查点 - 确保前端状态层和路由正常
  - 确保所有测试通过，如有问题请向用户确认。

- [x] 4. 前端新增组件
  - [x] 4.1 实现 GeometricCharacter 组件 (`src/components/GeometricCharacter.vue`)
    - Props：shape（'purple-rect' / 'black-rect' / 'orange-semi' / 'yellow-round'）
    - 使用 CSS 绘制四种几何形态，每个包含 2 个圆形"眼睛"元素和 1 个"嘴巴"元素
    - 以注释标注动画交互实现位置：鼠标眼睛跟随、打字状态、遮眼动作、confetti 彩带、沮丧表情
    - _需求：3.1, 3.2_

  - [x] 4.2 编写 GeometricCharacter 结构完整性属性测试 (`src/components/__tests__/GeometricCharacter.test.js`)
    - **属性 5：GeometricCharacter 结构完整性**
    - **验证需求：3.2**

- [x] 5. 前端新增视图页面
  - [x] 5.1 实现 LoginView (`src/views/LoginView.vue`)
    - 左右分栏布局，基准 1440px × 900px
    - 左侧：渐变灰色背景 #F5F7FA → #E5E7EB，展示 4 个 GeometricCharacter
    - 右侧：垂直居中 400px 宽登录卡片
    - 标题"欢迎回来" + 副标题"登录后查看您的财报分析与收藏"
    - 登录/注册 Tab 切换
    - 账号输入框（用户图标前缀，48px 高，12px 圆角，#E5E7EB 边框，聚焦 #2D6AFF）
    - 密码输入框（锁图标前缀，眼睛图标切换明文/密文）
    - "记住我30天"复选框（仅登录 Tab）
    - 登录按钮（#2D6AFF，圆角 40px）
    - 空值校验：账号或密码为空时显示错误提示，不发起请求
    - 底部"还没有账号？立即注册"链接切换到注册 Tab
    - 登录成功：存储 JWT、更新 UserStore、导航到首页
    - _需求：1.1, 1.2, 1.3, 1.4, 1.5, 1.6, 2.1, 2.2, 2.3, 2.4, 2.5, 2.6, 2.7, 2.8_

  - [x] 5.2 编写登录表单空值校验属性测试 (`src/views/__tests__/LoginView.test.js`)
    - **属性 2：登录表单空值校验**
    - **验证需求：2.6**

  - [x] 5.3 编写密码可见性切换属性测试 (`src/views/__tests__/LoginView.test.js`)
    - **属性 3：密码可见性切换**
    - **验证需求：2.3**

  - [x] 5.4 实现 CompareView (`src/views/CompareView.vue`)
    - 顶部复用 AppHeader
    - 两个 el-select 可搜索下拉框，默认贵州茅台和五粮液
    - 中间 ⇄ 交换按钮，点击调用 compareStore.swapCompanies()
    - 更改选项时重新加载对比数据
    - 左右两列展示六项核心财务指标卡片（营业收入、净利润、ROE、资产负债率、营收增长率、净利润增长率）
    - 每项指标旁显示环比变化箭头（上涨红色向上、下跌绿色向下）
    - ECharts 雷达图展示五维度对比（盈利能力、偿债能力、运营能力、成长能力、现金流），公司 A 蓝色 #2D6AFF，公司 B 橙色 #FF8C42
    - AI 对比分析文本区域 + "重新生成"按钮
    - _需求：5.1, 5.2, 5.3, 5.4, 5.5, 6.1, 6.2, 6.3, 7.1, 7.2, 7.3, 7.4_

  - [x] 5.5 编写对比指标卡片完整性属性测试 (`src/views/__tests__/CompareView.test.js`)
    - **属性 7：对比指标卡片完整性**
    - **验证需求：6.2**

  - [x] 5.6 编写变化值箭头颜色规则属性测试 (`src/views/__tests__/CompareView.test.js`)
    - **属性 8：变化值箭头颜色规则**
    - **验证需求：6.3**

  - [x] 5.7 实现 SearchResultsView (`src/views/SearchResultsView.vue`)
    - 顶部复用 AppHeader，搜索框预填 route.query.q
    - 结果标题"搜索结果：共 N 条"
    - 每行 2 个网格布局展示搜索结果卡片（公司名称、股票代码、涨跌幅、"查看详情"按钮）
    - 点击"查看详情"导航到 /stock/{股票代码}
    - 空结果显示无结果状态提示
    - 使用 Mock 搜索数据，根据 route.query.q 过滤 mockStockList
    - _需求：10.1, 10.2, 10.3, 10.4, 10.5, 11.1, 11.2, 11.3_

  - [x] 5.8 编写搜索结果计数一致性属性测试 (`src/views/__tests__/SearchResultsView.test.js`)
    - **属性 9：搜索结果计数一致性**
    - **验证需求：10.2**

  - [x] 5.9 编写搜索结果卡片信息完整性属性测试 (`src/views/__tests__/SearchResultsView.test.js`)
    - **属性 10：搜索结果卡片信息完整性**
    - **验证需求：10.3**

  - [x] 5.10 编写搜索结果导航正确性属性测试 (`src/views/__tests__/SearchResultsView.test.js`)
    - **属性 11：搜索结果导航正确性**
    - **验证需求：10.4**

- [x] 6. 前端整合与导航更新
  - [x] 6.1 更新 AppHeader 搜索导航
    - 搜索提交改为导航到 /search?q={keyword}（而非直接 /stock/{code}）
    - 未登录时"登录/注册"按钮导航到 /login（而非调用 userStore.login()）
    - _需求：10.1, 11.1_

  - [x] 6.2 更新 UserCenterView 导航
    - "对比"导航项改为 router-link 指向 /compare
    - _需求：9.1_

- [x] 7. 检查点 - 确保前端所有页面和组件正常
  - 确保所有测试通过，如有问题请向用户确认。

- [x] 8. Spring Boot 后端项目初始化
  - [x] 8.1 创建 Spring Boot 项目结构与 pom.xml
    - 在项目根目录创建 `backend/` 目录
    - 创建 pom.xml：Spring Boot 3.2.5 parent，声明 MyBatis-Plus 3.5.5、MySQL Connector 8.0、Spring Data Redis、Spring Security、Knife4j、Lombok、Hutool、OkHttp、jqwik 依赖
    - 创建包结构：com.financial.assistant 下的 controller/、service/impl/、mapper/、entity/、dto/、config/、interceptor/、common/、util/
    - 创建主启动类 FinancialAssistantApplication.java
    - _需求：12.1, 12.3_

  - [x] 8.2 创建 application.yml 配置文件
    - 配置 server.port=8080
    - 配置 MySQL 数据库连接（url、username、password 使用环境变量）
    - 配置 Redis 连接（host、port）
    - 配置 JWT 密钥和过期时间（jwt.secret、jwt.expiration=86400000）
    - 配置 MyBatis-Plus（mapper-locations、map-underscore-to-camel-case）
    - 配置 Knife4j（enable: true）
    - _需求：12.2_

  - [x] 8.3 实现统一响应包装类 Result (`common/Result.java`)
    - 包含 code（int）、message（String）、data（T 泛型）三个字段
    - 提供 success(T data) 静态方法：code=200, message="success"
    - 提供 error(int code, String message) 静态方法
    - _需求：21.1, 21.2, 21.3_

  - [x] 8.4 实现 JwtUtil 工具类 (`util/JwtUtil.java`)
    - generateToken(Long userId, String username)：生成 JWT 令牌
    - parseToken(String token)：解析 JWT 令牌，返回 Claims
    - validateToken(String token)：验证令牌有效性
    - 从 application.yml 读取 secret 和 expiration 配置
    - _需求：14.2, 14.4_

- [x] 9. 后端实体类与 Mapper 层
  - [x] 9.1 创建实体类
    - User 实体（@TableName("t_user")）：id、username、password、nickname、avatar、createTime、updateTime
    - Favorite 实体（@TableName("t_favorite")）：id、userId、stockCode、stockName、createTime
    - SearchHistory 实体（@TableName("t_search_history")）：id、userId、keyword、stockCode、stockName、createTime
    - StockBasic 实体（@TableName("t_stock_basic")）：id、code、name、industry、listingDate、marketCap
    - 使用 Lombok @Data 注解，MyBatis-Plus @TableId(type = IdType.AUTO)
    - _需求：13.1, 13.2, 13.3, 13.4_

  - [x] 9.2 创建 DTO/VO 类
    - LoginRequest（@NotBlank username、@NotBlank password）
    - CompareRequest（@NotBlank codeA、@NotBlank codeB）
    - AIInterpretRequest（@NotBlank stockCode、@NotNull Integer year）
    - FavoriteRequest（@NotBlank stockCode、@NotBlank stockName）
    - CompareDataVO、RadarDataVO、CompanyFinancialMetrics
    - _需求：14.1, 14.2, 17.1, 17.2_

  - [x] 9.3 创建 Mapper 接口
    - UserMapper extends BaseMapper\<User\>
    - FavoriteMapper extends BaseMapper\<Favorite\>
    - SearchHistoryMapper extends BaseMapper\<SearchHistory\>
    - StockBasicMapper extends BaseMapper\<StockBasic\>
    - _需求：12.3_

- [x] 10. 后端配置层
  - [x] 10.1 实现 CORS 跨域配置 (`config/CorsConfig.java`)
    - 允许 localhost:5173 来源
    - 允许 GET、POST、PUT、DELETE、OPTIONS 方法
    - 允许 Authorization、Content-Type 等请求头
    - _需求：18.1_

  - [x] 10.2 实现 JWT 认证拦截器 (`interceptor/JwtInterceptor.java`)
    - 对除 /api/user/login 和 /api/user/register 以外的请求验证 JWT
    - 从 Authorization 请求头提取 Bearer token
    - 令牌无效/过期/缺失时返回 401 和对应错误信息
    - 验证通过后将 userId 存入请求属性
    - _需求：14.4, 14.5_

  - [x] 10.3 实现全局异常处理器 (`common/GlobalExceptionHandler.java`)
    - 捕获 MethodArgumentNotValidException → 400 + 校验错误信息
    - 捕获 HttpMessageNotReadableException → 400 + "请求参数格式错误"
    - 捕获自定义 BusinessException → 对应状态码 + 业务错误描述
    - 捕获 Exception 兜底 → 500 + "服务器内部错误"
    - 定义 BusinessException 自定义异常类
    - _需求：18.2, 18.3, 18.4_

  - [x] 10.4 实现 Knife4j 配置 (`config/Knife4jConfig.java`)
    - 配置 API 文档分组和扫描路径
    - _需求：12.1_

  - [x] 10.5 配置 WebMvcConfigurer 注册拦截器
    - 注册 JwtInterceptor，排除 /api/user/login 和 /api/user/register 路径
    - _需求：14.4_

- [x] 11. 检查点 - 确保后端项目可编译启动
  - 确保所有测试通过，如有问题请向用户确认。

- [x] 12. 后端 Service 层与 Controller 层
  - [x] 12.1 实现 UserService 与 UserController
    - UserService：register（BCrypt 加密密码存储）、login（BCrypt 验证密码，生成 JWT）、getUserInfo、addFavorite、removeFavorite、getFavorites、getHistory
    - UserController：POST /api/user/register、POST /api/user/login、GET /api/user/info、POST /api/user/favorite、DELETE /api/user/favorite/{stockCode}、GET /api/user/favorites、GET /api/user/history
    - 注册用户名已存在抛出 BusinessException(409)，登录密码错误抛出 BusinessException(401)
    - _需求：14.1, 14.2, 14.3, 14.6, 19.1, 19.2, 19.3, 19.4_

  - [x] 12.2 实现 StockService 与 StockController
    - StockService：getStockList、getStockDetail、getFinancialData、searchStocks
    - StockController：GET /api/stock/list、GET /api/stock/detail/{code}、GET /api/stock/financial/{code}?year=、GET /api/stock/search?keyword=
    - 提供 Mock 财务数据（贵州茅台和五粮液多年数据）
    - 股票代码不存在抛出 BusinessException(404)
    - 搜索时自动记录搜索历史到 SearchHistory 表
    - _需求：15.1, 15.2, 15.3, 15.4, 15.5, 19.5_

  - [x] 12.3 实现 AIService 与 AIController
    - AIService：getInterpretation（返回 Mock AI 解读文本）
    - AIController：POST /api/ai/interpret，接收 stockCode 和 year
    - _需求：16.1, 16.2_

  - [x] 12.4 实现 CompareService 与 CompareController
    - CompareService：getCompareData、getRadarData、getAICompareAnalysis（返回 Mock 数据）
    - CompareController：POST /api/compare/analyze、POST /api/compare/radar、POST /api/compare/ai-analysis
    - _需求：17.1, 17.2, 17.3_

- [x] 13. 后端测试
  - [x] 13.1 编写后端注册/登录/获取用户信息 round-trip 属性测试
    - **属性 12：后端注册/登录/获取用户信息 round-trip**
    - **验证需求：14.1, 14.2, 14.3, 14.6**

  - [x] 13.2 编写后端 JWT 令牌验证属性测试
    - **属性 13：后端 JWT 令牌验证**
    - **验证需求：14.4, 14.5**

  - [x] 13.3 编写后端股票详情代码匹配属性测试
    - **属性 14：后端股票详情代码匹配**
    - **验证需求：15.2**

  - [x] 13.4 编写后端财务数据年份匹配属性测试
    - **属性 15：后端财务数据年份匹配**
    - **验证需求：15.3**

  - [x] 13.5 编写后端股票搜索相关性属性测试
    - **属性 16：后端股票搜索相关性**
    - **验证需求：15.4**

  - [x] 13.6 编写后端对比分析数据完整性属性测试
    - **属性 17：后端对比分析数据完整性**
    - **验证需求：17.1**

  - [x] 13.7 编写后端雷达图数据维度一致性属性测试
    - **属性 18：后端雷达图数据维度一致性**
    - **验证需求：17.2**

  - [x] 13.8 编写后端统一响应格式一致性属性测试
    - **属性 19：后端统一响应格式一致性**
    - **验证需求：18.2, 21.1, 21.2, 21.3**

  - [x] 13.9 编写后端收藏增删 round-trip 属性测试
    - **属性 20：后端收藏增删 round-trip**
    - **验证需求：19.1, 19.2, 19.3**

  - [x] 13.10 编写后端搜索自动记录历史属性测试
    - **属性 21：后端搜索自动记录历史**
    - **验证需求：19.5**

- [x] 14. 最终检查点 - 确保前后端所有测试通过
  - 确保所有测试通过，如有问题请向用户确认。

## 备注

- 标记 `*` 的子任务为可选任务，可跳过以加速 MVP 开发
- 每个任务引用了具体的需求编号，确保需求可追溯
- 检查点任务用于阶段性验证，确保增量开发的正确性
- 前端属性测试使用 fast-check 库，后端属性测试使用 jqwik 库
- 前端先以 Mock 数据驱动开发，后端就绪后切换到真实 API
- 后端项目位于 `backend/` 目录，与前端项目并行存在
