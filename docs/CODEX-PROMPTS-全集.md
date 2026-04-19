# AI 智能投研平台 — Codex 执行提示词全集

> **使用说明**：本文档包含按迭代优先级排列的完整提示词集合。每条提示词自包含，可独立发送给 Codex / GPT-5.4 执行。建议配合 `docs/PRD-功能缺口需求文档.md` 一起提供给模型作为背景上下文。
>
> **命名约定**：`PROMPT-S1-xx` = Sprint 1（核心数据补全），`PROMPT-S2-xx` = Sprint 2（首页真实数据），以此类推。

---

## 〇、全局系统提示词（每次会话开始时发送一次）

```
你是一名全栈高级工程师，正在维护一个 AI 智能投研股票分析平台。请严格遵守以下约束：

【项目技术栈】
- 后端：Spring Boot 2.x + MyBatis-Plus + MySQL 8.4 + Redis 7 + Flyway 迁移
- 前端：Vue 3 (Composition API <script setup>) + Vite + Pinia + Vue Router + Tailwind CSS
- 部署：Docker Compose（mysql / redis / backend / frontend 四个服务）
- 数据源：AKShare（Python 脚本，通过 AkshareCliClient 调用）

【编码规范 — 后端】
- 所有接口返回 `Result<T>` 包装（com.financial.assistant.common.Result）
- 分页接口返回 `PageResult<T>`（字段：records, total, page, size）
- DTO 命名：请求用 `XxxRequest`，响应用 `XxxView` 或 `XxxResponse`
- 参数校验使用 `@Valid` + JSR 303 注解（@NotBlank, @Pattern, @Size, @Min, @Max）
- 实体类使用 Lombok @Data，MyBatis-Plus @TableName / @TableId / @TableField
- 计算型/非持久化字段使用 `@TableField(exist = false)`
- Controller 使用 @RequiredArgsConstructor 注入，方法使用 @Operation (Swagger) 注解
- 新建表必须同时创建 Flyway 迁移脚本放在 backend/src/main/resources/db/migration/

【编码规范 — 前端】
- API 层统一放在 src/api/ 目录，每个函数遵循如下模式：
  export async function xxx(params) {
    try { return await apiClient.get/post('/path', ...) }
    catch (error) { if (canUseDevFallback(error)) return <mock>; throw error }
  }
- Pinia Store 放在 src/stores/，使用 Options API 风格 (defineStore + state/getters/actions)
- 页面组件放在 src/views/，子组件放在 src/components/
- 使用 Tailwind CSS utility classes，不写自定义 CSS（除非覆盖第三方组件）

【安全要求】
- 公开接口：/api/stock/*, /api/compare/*, POST /api/ai/interpret, /api/user/login, /api/user/register, GET /api/research/report/{code}
- 其他接口需要 JWT（Authorization: Bearer <token>），从 request.getAttribute("userId") 获取用户 ID
- Admin 接口需要调用 userService.requireAdmin(userId)
- 不要在前端硬编码任何密钥或敏感信息

【重要约束】
- 不要修改现有已通过测试的业务逻辑
- 不要引入新的第三方依赖，除非任务明确要求
- 每个改动都要保持向后兼容，不得破坏已有 API 契约
- 数据库字段使用 snake_case，Java 字段使用 camelCase，MyBatis-Plus 自动映射
- 前端字段名与后端 DTO 字段名保持一致（camelCase）
```
请先列出你将要修改的所有文件和方法，确认后再开始写代码

---

## 一、Sprint 1：核心数据补全（P0 优先级）

### PROMPT-S1-01：StockBasic 补充 price 字段（后端）

```
【任务】GAP-S01/S02/S03：为 StockBasic 实体增加 price 字段，在所有股票查询接口中返回最新股价。

【背景】
当前 StockBasic 实体（backend/src/main/java/com/financial/assistant/entity/StockBasic.java）
有多个 @TableField(exist = false) 的 transient 字段（change, pe, pb, marketCap, roe, debtRatio 等），
但缺少 price（最新股价）字段。前端 DetailView.vue、SearchResultsView.vue、ScreenerView.vue 
都需要展示 stock.price，但后端从未填充此值。

最新报价存储在 t_quote_snapshot 表中：
- close_price: 最新收盘价
- change_percent: 涨跌幅
- pe, pb, market_value: 估值指标
对应实体：QuoteSnapshot.java（字段：closePrice, changePercent, pe, pb, marketValue）

【具体修改】

1. StockBasic.java — 在现有 transient 字段区域（change 字段附近）添加：
   @TableField(exist = false)
   private Double price;

2. StockServiceImpl.java — 修改 enrichWithLatestMetrics 方法：
   当前该方法从 financialTrend 获取 roe/debtRatio 等，但不填充 price/change/pe/pb/marketCap。
   需要在此方法中增加从 QuoteSnapshot 获取最新报价的逻辑：
   
   a. 注入 QuoteSnapshotMapper（MyBatis-Plus BaseMapper）
   b. 查询该 stock.code 在 t_quote_snapshot 中最新一条记录（按 trade_date DESC LIMIT 1）
   c. 如果找到，设置：
      stock.setPrice(snapshot.getClosePrice());
      stock.setChange(snapshot.getChangePercent());
      stock.setPe(snapshot.getPe());
      stock.setPb(snapshot.getPb());
      stock.setMarketCap(formatMarketCap(snapshot.getMarketValue()));
   d. formatMarketCap 是一个私有方法，将 Double 亿元值格式化为 "1234.56亿" 字符串

3. 确保以下接口全部返回 price 字段：
   - GET /api/stock/list（getStockList 方法需要对每只股票调用报价填充）
   - GET /api/stock/detail/{code}
   - GET /api/stock/search
   - GET /api/stock/screener

【注意】
- getStockList() 当前使用 Redis 缓存（5分钟 TTL），报价填充应在缓存之后执行，
  或者在缓存层面一并缓存报价数据
- enrichWithLatestMetrics 已经做了 objectMapper.convertValue 深拷贝，
  在拷贝后的对象上设置 price 即可
- 如果 t_quote_snapshot 中无该股票数据，price 保持 null

【不要做】
- 不要修改 QuoteSnapshot 实体
- 不要修改数据同步逻辑
- 不要改动 enrichWithFactorScore 的评分算法
```

### PROMPT-S1-02：FavoriteView DTO 扩展字段（后端）

```
【任务】GAP-U01：扩展 FavoriteView DTO，增加 industry、price、change、marketCap 字段。

【背景】
当前 FavoriteView.java（backend/src/main/java/com/financial/assistant/dto/FavoriteView.java）
仅包含：stockCode, stockName, tags, note, researchStatus, createTime。
前端 UserCenterView.vue 和 Sidebar.vue 需要展示行情信息和行业。

【具体修改】

1. FavoriteView.java — 增加字段：
   private String industry;
   private Double price;
   private Double change;
   private String marketCap;

2. UserServiceImpl.java — 修改 getFavorites 方法：
   当前该方法查询 t_favorite 表后直接映射为 FavoriteView。
   需要在映射后，为每个 FavoriteView 关联查询补充行情与行业信息：
   
   a. 从 t_stock_basic 表按 code 查询 industry 字段
   b. 从 t_quote_snapshot 表按 code 查询最新一条记录，获取 closePrice, changePercent, marketValue
   c. 填充到 FavoriteView 对应字段
   
   注意：getFavorites 返回分页结果，建议先批量收集所有 stockCode，
   一次查询所有相关 StockBasic 和 QuoteSnapshot，避免 N+1 查询问题。

【性能要求】
- 自选股列表通常不超过 50 只，但仍应使用 IN 查询而非逐条查询
- 可以使用 MyBatis-Plus 的 LambdaQueryWrapper:
  List<StockBasic> basics = stockBasicMapper.selectList(
      new LambdaQueryWrapper<StockBasic>().in(StockBasic::getCode, codes));

【不要做】
- 不要修改 t_favorite 表结构
- 不要修改 addFavorite / removeFavorite 接口
- 不要修改 UserController 中的端点签名
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S1-03：选股器增加 PE 区间和 market 参数（后端）

```
【任务】GAP-S07 + GAP-S08：在选股器接口增加 PE 区间筛选和市场板块参数。

【背景】
当前 StockScreenerQuery.java 支持的筛选参数：
keyword, industry, minRoe, maxDebtRatio, minYoyRevenue, minYoyNetProfit, minFactorScore,
sortBy, order, page, size。

前端 ScreenerView.vue 有 PE Min/Max 输入框（绑定到本地 ref peMin/peMax）和
市场切换按钮（'全部A股', '沪深主板', '创业板', '科创板'，绑定到 activeMarket ref），
但这些筛选条件当前仅在前端本地过滤，未传递给后端。

【具体修改】

1. StockScreenerQuery.java — 增加字段：
   private Double minPe;
   private Double maxPe;
   
   @Size(max = 20, message = "市场参数长度不能超过 20 个字符")
   private String market;

   同时在 sortBy 的 @Pattern 正则中加入 "pe"：
   ^(code|name|roe|debtRatio|yoyRevenue|yoyNetProfit|change|pe|factorScore|...)$

2. StockServiceImpl.java — 修改 matchesScreener 私有方法：
   增加 PE 和 market 过滤条件：
   
   // PE 区间过滤（stock.pe 来自 enrichWithLatestMetrics 的报价填充）
   if (query.getMinPe() != null && (stock.getPe() == null || stock.getPe() < query.getMinPe())) return false;
   if (query.getMaxPe() != null && (stock.getPe() == null || stock.getPe() > query.getMaxPe())) return false;
   
   // 市场过滤（stock.market 是 StockBasic 的持久化字段，值如 "主板"、"创业板"、"科创板"）
   if (query.getMarket() != null && !query.getMarket().isEmpty()) {
       if (!query.getMarket().equals(stock.getMarket())) return false;
   }

3. StockServiceImpl.java — 修改 buildComparator 方法：
   增加 pe 排序分支：
   case "pe" -> Comparator.comparingDouble(s -> s.getPe() != null ? s.getPe() : Double.MAX_VALUE);

【依赖】
- 此任务依赖 PROMPT-S1-01（price/pe 字段填充），需在其完成后执行
- 执行后需要同步修改前端（PROMPT-S1-04）

【不要做】
- 不要修改 StockController 端点签名（@ModelAttribute StockScreenerQuery 自动绑定新字段）
- 不要修改评分算法
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S1-04：选股器前端接入 PE/market 参数 + 分页 + 排序（前端）

```
【任务】GAP-B03 + GAP-B04 + GAP-B05 + 前端对齐 S07/S08：
选股器页面接入后端新增的 PE 区间、市场筛选、分页和排序功能。

【背景】
当前 ScreenerView.vue 的问题：
1. peMin/peMax 是本地 ref，未传递给 store/API
2. activeMarket 按代码前缀在前端过滤，应改为传后端 market 参数
3. 结果硬截为前 8 条（rows computed 中 .slice(0,8)），无分页控件
4. 表头无排序点击交互
5. 字段名 stock.revenueGrowth 与后端 yoyRevenue 不一致

store（src/stores/screener.js）的 defaultFilters 和 fetchResults 方法需要同步更新。

【具体修改】

1. src/stores/screener.js：
   a. defaultFilters() 增加：
      minPe: '',
      maxPe: '',
      market: '',
   b. fetchResults() 的参数对象增加：
      minPe: toQueryValue(this.filters.minPe),
      maxPe: toQueryValue(this.filters.maxPe),
      market: toQueryValue(this.filters.market),

2. src/views/ScreenerView.vue <script setup> 部分：
   a. 删除本地 peMin/peMax ref，改为绑定 store.filters.minPe 和 store.filters.maxPe
   b. 修改 activeMarket 逻辑：
      - 将 '全部A股' 映射为 '' (空)
      - '沪深主板' 映射为 '主板'
      - '创业板' 映射为 '创业板'  
      - '科创板' 映射为 '科创板'
      点击时调用 store.updateFilter('market', mappedValue) 并触发 store.fetchResults()
   c. 删除 rows computed 中的 .slice(0, 8) 截断和前端 PE/market 过滤逻辑，
      直接使用 store.results
   d. 修改表格中 stock.revenueGrowth 为 stock.yoyRevenue，与后端字段对齐

3. src/views/ScreenerView.vue <template> 部分：
   a. PE 输入框改绑定：
      <input v-model="store.filters.minPe" ... />
      <input v-model="store.filters.maxPe" ... />
   b. 表头添加排序交互：
      <th @click="toggleSort('code')" class="cursor-pointer">
        代码 <span v-if="store.filters.sortBy === 'code'">{{ store.filters.order === 'asc' ? '↑' : '↓' }}</span>
      </th>
      对所有可排序列重复此模式（code, name, pe, roe, yoyRevenue, change, factorScore）
   c. 表格底部添加分页器：
      <div class="pagination" v-if="store.totalPages > 1">
        <button :disabled="store.filters.page <= 1" @click="changePage(store.filters.page - 1)">上一页</button>
        <span>{{ store.filters.page }} / {{ store.totalPages }}</span>
        <button :disabled="store.filters.page >= store.totalPages" @click="changePage(store.filters.page + 1)">下一页</button>
      </div>

4. 新增 script 方法：
   function toggleSort(field) {
     if (store.filters.sortBy === field) {
       store.updateFilter('order', store.filters.order === 'asc' ? 'desc' : 'asc')
     } else {
       store.updateFilter('sortBy', field)
       store.updateFilter('order', 'desc')
     }
     store.setPage(1)
     store.fetchResults()
   }
   
   function changePage(page) {
     store.setPage(page)
     store.fetchResults()
   }

【不要做】
- 不要修改 src/api/stock.js 中 screenStocks 函数的签名（它已经透传 params 对象）
- 不要删除 dev-fallback 逻辑
- 不要修改选股器以外的页面
```

---

## 二、Sprint 2：首页真实数据接入（P1 优先级）

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S2-01：首页 Sidebar 接入真实自选股（前端）

```
【任务】GAP-B07：将首页 Sidebar.vue 的硬编码自选股替换为用户真实自选数据。

【背景】
当前 src/components/home/Sidebar.vue 使用硬编码 stocks 数组：
const stocks = [
  { name: '贵州茅台', code: '600519.SH', detailCode: '600519', price: '1,684.20', change: '-0.85%', up: false },
  ...
]

用户自选数据可通过 src/stores/user.js 的 useUserStore 获取：
- store.isLoggedIn 判断登录态
- store.favorites 包含自选列表（来自 GET /api/user/favorites）
- FavoriteView 字段：stockCode, stockName, tags, note, researchStatus, createTime
  （PROMPT-S1-02 完成后还会有 industry, price, change, marketCap）

【具体修改】

1. Sidebar.vue <script setup>：
   a. 导入：import { useUserStore } from '@/stores/user.js'
   b. 导入：import { computed, onMounted } from 'vue'
   c. const userStore = useUserStore()
   d. onMounted 中：如果 userStore.isLoggedIn 且 favorites 未加载，调用 userStore.fetchFavorites()
   e. 将 const stocks = [...] 改为 computed：
      const stocks = computed(() => {
        if (!userStore.isLoggedIn || !userStore.favorites.length) return defaultStocks
        return userStore.favorites.slice(0, 5).map(fav => ({
          name: fav.stockName,
          code: fav.stockCode + (fav.stockCode.startsWith('6') ? '.SH' : '.SZ'),
          detailCode: fav.stockCode,
          price: fav.price != null ? fav.price.toLocaleString('zh-CN', { minimumFractionDigits: 2 }) : '--',
          change: fav.change != null ? (fav.change >= 0 ? '+' : '') + fav.change.toFixed(2) + '%' : '--',
          up: fav.change != null ? fav.change >= 0 : true
        }))
      })
   f. 保留原始硬编码数据作为 defaultStocks（未登录或无自选时的降级展示）

2. 模板不需要修改（已经使用 v-for="stock in stocks"）

【注意】
- 此任务依赖 PROMPT-S1-02（FavoriteView 字段扩展），否则 price/change 为 null
- 如果 PROMPT-S1-02 尚未完成，price/change 会显示 '--'，不会报错
- 不要移除 newsList 和其他 Sidebar 区域的内容
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S2-02：DetailView 接入 AI 解读（前端）

```
【任务】GAP-B01：在个股详情页接入 AI 解读接口。

【背景】
后端已有 POST /api/ai/interpret（入参：stockCode, year）返回 ContentResponse：
{ content, provider, source, fallback, generatedAt }

前端已有：
- src/composables/useAI.js：提供 fetchAI(code, year) 方法
- src/api/stock.js：getAIInterpretation(code, year) 函数
- DetailView.vue 中有 AI 分析区域，但未直接调用 AI 接口

当前 DetailView.vue 的 AI 相关逻辑：
- 通过 researchReportStore.generateReport() 生成完整研报（包含 aiConclusion）
- 但缺少轻量级的"AI 快速解读"功能

【具体修改】

1. src/views/DetailView.vue <script setup>：
   a. 导入 useAI：import { useAI } from '@/composables/useAI.js'
   b. 解构：const { content: aiContent, loading: aiLoading, error: aiError, provider: aiProvider, fallback: aiFallback, fetchAI } = useAI()
   c. 在 onMounted 或 watch(stockCode) 中调用：
      fetchAI(stockCode, selectedYear)
   d. 当用户切换年份时重新调用 fetchAI

2. src/views/DetailView.vue <template>：
   在已有的 AI 分析区域（或新建一个 card 区域），添加：
   
   <section class="card card-pad" v-if="aiContent || aiLoading">
     <div class="flex items-center justify-between mb-4">
       <h2>AI 快速解读</h2>
       <span v-if="aiProvider" class="text-xs text-secondary">{{ aiProvider }}</span>
     </div>
     <div v-if="aiLoading" class="text-secondary">AI 正在分析...</div>
     <div v-else-if="aiError" class="text-tertiary">{{ aiError }}</div>
     <div v-else class="prose prose-sm" v-html="renderMarkdown(aiContent)"></div>
     <div v-if="aiFallback" class="text-xs text-secondary mt-2">
       ⚠ 当前为模板生成内容，非 AI 实时分析
     </div>
   </section>

   如果项目没有 markdown 渲染器，用 <pre class="whitespace-pre-wrap">{{ aiContent }}</pre> 替代 v-html。

【注意】
- useAI composable 内部已经处理了 loading/error 状态
- 不要与已有的 researchReportStore 冲突——AI 快速解读是轻量功能，研报生成是重量级功能
- 不要修改 useAI.js composable 本身
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S2-03：首页 ResearchReports 接入真实研报（前端）

```
【任务】GAP-B06：将首页精选研报区域从硬编码替换为真实研报快照。

【背景】
当前 src/components/home/ResearchReports.vue 使用硬编码 reports 数组（2 条带外部图片的卡片）。
后端已有 GET /api/research/reports（需登录），返回 PageResult<ReportSnapshotView>：
{ records: [{ id, stockCode, stockName, year, summary, reportMarkdown, createTime }], total, page, size }

前端 API：src/api/research.js 的 getResearchReports(params)

【具体修改】

1. ResearchReports.vue <script setup>：
   a. 导入：
      import { ref, onMounted, computed } from 'vue'
      import { useUserStore } from '@/stores/user.js'
      import { getResearchReports } from '@/api/research.js'
   b. const userStore = useUserStore()
   c. const realReports = ref([])
   d. const loading = ref(false)
   e. onMounted(async () => {
        if (!userStore.isLoggedIn) return
        loading.value = true
        try {
          const result = await getResearchReports({ page: 1, size: 2, sort: 'latest' })
          realReports.value = result?.records || []
        } catch (e) { /* 静默失败，降级显示默认卡片 */ }
        finally { loading.value = false }
      })
   f. 保留原 reports 硬编码数组，重命名为 defaultReports
   g. const reports = computed(() => {
        if (realReports.value.length > 0) {
          return realReports.value.map(r => ({
            tag: '深度研报',
            date: r.createTime ? new Date(r.createTime).toLocaleDateString('zh-CN') : '',
            title: `${r.stockName}（${r.stockCode}）${r.year}年度研究报告`,
            summary: r.summary || '点击查看完整研报内容',
            alt: r.stockName,
            image: null, // 真实研报无封面图
            tagClass: `${tagBaseClass} bg-primary/10 text-primary`,
            id: r.id
          }))
        }
        return defaultReports
      })

2. 模板微调：
   - 图片区域：当 report.image 为 null 时，显示一个带股票名称的占位 div
   - RouterLink 的 to：真实研报链接到 /reports（或 /reports?id=${report.id}）

【注意】
- getResearchReports 需要登录态（JWT），未登录时跳过请求，显示默认卡片
- 不要删除默认卡片数据——它们是未登录或无研报时的降级展示
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S2-04：搜索接口增加筛选参数（后端）

```
【任务】GAP-S04：搜索接口增加 industry、market、page、size 参数，返回分页结果。

【背景】
当前 GET /api/stock/search 仅支持 keyword 参数：
- StockController.searchStocks(keyword, request) -> Result<List<StockBasic>>
- StockServiceImpl.searchStocks(keyword, userId) 固定返回最多 20 条

前端 SearchResultsView.vue 有行业和市场筛选 UI，但后端不支持。

【具体修改】

1. 新建 StockSearchQuery.java（dto 包下）：
   @Data
   public class StockSearchQuery {
     @Size(max = 50) private String keyword;
     @Size(max = 100) private String industry;
     @Size(max = 20) private String market;
     @Min(1) private Integer page = 1;
     @Min(1) @Max(100) private Integer size = 20;
   }

2. StockService.java 接口 — 新增方法（保留旧签名兼容）：
   PageResult<StockBasic> searchStocks(StockSearchQuery query, Long userId);

3. StockServiceImpl.java — 实现新方法：
   a. 复用现有搜索逻辑（按 code/name 模糊匹配）
   b. 增加 industry 和 market 过滤
   c. 对结果进行分页（subList）
   d. 仍然记录搜索历史（如果 userId != null）
   e. 调用 enrichWithLatestMetrics 填充 price 等字段

4. StockController.java — 新增重载或修改现有端点：
   建议保持现有 /search 端点兼容，改为接受 @ModelAttribute StockSearchQuery：
   
   @GetMapping("/search")
   public Result<PageResult<StockBasic>> searchStocks(
       @Valid @ModelAttribute StockSearchQuery query,
       HttpServletRequest request) {
     Long userId = (Long) request.getAttribute("userId");
     return Result.success(stockService.searchStocks(query, userId));
   }

   注意：返回类型从 Result<List<StockBasic>> 变为 Result<PageResult<StockBasic>>。
   前端需要同步适配（PROMPT-S2-05）。

5. 前端适配（可与本 prompt 一起执行）：
   src/api/stock.js 的 searchStocks 函数改为传完整 params：
   export async function searchStocks(params = {}) {
     try { return await apiClient.get('/stock/search', { params }) }
     catch (error) { ... }
   }
   
   src/stores/search.js 的 search action 改为传对象而非纯 keyword。

【不要做】
- 不要删除搜索历史记录功能
- 不要修改 t_search_history 表
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S2-05：DetailView 接入研究备注编辑（前端）

```
【任务】GAP-B09：在个股详情页添加研究备注的查看和编辑功能。

【背景】
后端已有：
- GET /api/research/note/{stockCode}：返回 ResearchNoteView（stockCode, tags, note, researchStatus, createTime, updateTime）
- POST /api/research/note：保存备注（入参：stockCode, tags, note, researchStatus）

前端已有：
- src/api/user.js: getResearchNote(stockCode), saveResearchNote(payload)
- 研报中心详情抽屉已接入编辑
- useUserStore 有 saveResearchNote action

【具体修改】

1. src/views/DetailView.vue <script setup>：
   a. 导入：import { getResearchNote, saveResearchNote } from '@/api/user.js'
   b. 新增响应式状态：
      const researchNote = ref({ tags: '', note: '', researchStatus: 'watching' })
      const noteLoading = ref(false)
      const noteSaving = ref(false)
      const noteExpanded = ref(false)
   c. 在 onMounted（stock 加载后）拉取备注：
      if (userStore.isLoggedIn) {
        noteLoading.value = true
        try { researchNote.value = await getResearchNote(stockCode) }
        catch (e) { /* 无备注时使用默认值 */ }
        finally { noteLoading.value = false }
      }
   d. 保存方法：
      async function handleSaveNote() {
        noteSaving.value = true
        try {
          await saveResearchNote({
            stockCode: stockCode,
            tags: researchNote.value.tags,
            note: researchNote.value.note,
            researchStatus: researchNote.value.researchStatus
          })
          // 提示保存成功
        } catch (e) { /* 提示保存失败 */ }
        finally { noteSaving.value = false }
      }

2. src/views/DetailView.vue <template>：
   在详情页侧边栏或主内容区底部添加备注区域：
   
   <section class="card card-pad" v-if="userStore.isLoggedIn">
     <div class="flex items-center justify-between cursor-pointer" @click="noteExpanded = !noteExpanded">
       <h2>我的研究笔记</h2>
       <span>{{ noteExpanded ? '收起' : '展开' }}</span>
     </div>
     <div v-if="noteExpanded" class="mt-4 space-y-3">
       <label>
         <span class="text-xs text-secondary">研究状态</span>
         <select v-model="researchNote.researchStatus" class="select">
           <option value="watching">观察中</option>
           <option value="researching">研究中</option>
           <option value="holding">持有</option>
           <option value="archived">已归档</option>
         </select>
       </label>
       <label>
         <span class="text-xs text-secondary">标签（逗号分隔）</span>
         <input v-model="researchNote.tags" class="field" placeholder="如：价值投资,长期持有" />
       </label>
       <label>
         <span class="text-xs text-secondary">笔记</span>
         <textarea v-model="researchNote.note" class="field" rows="4" placeholder="记录你的研究心得..."></textarea>
       </label>
       <button class="btn btn-primary" :disabled="noteSaving" @click="handleSaveNote">
         {{ noteSaving ? '保存中...' : '保存笔记' }}
       </button>
     </div>
   </section>

【注意】
- 仅登录用户可见此区域
- 不要修改现有的研报中心备注编辑逻辑
```

---

## 三、Sprint 3：首页行情与市场数据（P1-P2 优先级）

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S3-01：市场指数行情接口（后端全栈）

```
【任务】GAP-H01：新建市场指数行情接口，为首页行情条提供实时数据。

【背景】
前端 MarketStrip.vue 展示五大指数（上证/深证/创业板/科创50/恒生），当前全部硬编码。
需要新建后端接口、数据表、同步任务，并修改前端接入。

AKShare 提供 stock_zh_index_spot_em() 函数可获取 A 股指数实时行情。
项目已有 AkshareCliClient 调用 Python 脚本的架构（参考 backend/scripts/akshare_sync.py）。

【后端修改】

1. Flyway 迁移脚本（V20__create_market_index_table.sql，放在 db/migration/ 下）：
   CREATE TABLE IF NOT EXISTS t_market_index (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     code VARCHAR(20) NOT NULL COMMENT '指数代码',
     name VARCHAR(50) NOT NULL COMMENT '指数名称',
     point DOUBLE COMMENT '最新点位',
     change_amount DOUBLE COMMENT '涨跌额',
     change_percent DOUBLE COMMENT '涨跌幅(%)',
     volume DOUBLE COMMENT '成交量',
     amount DOUBLE COMMENT '成交额',
     update_time DATETIME COMMENT '数据更新时间',
     sync_time DATETIME DEFAULT CURRENT_TIMESTAMP COMMENT '同步时间',
     UNIQUE KEY uk_code (code)
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
   
   注意：Flyway 版本号查看 db/migration/ 下已有的最大版本号，在其基础上 +1。

2. 实体类 MarketIndex.java（entity 包下）：
   @Data @TableName("t_market_index") + 对应字段

3. MarketIndexMapper.java（mapper 包下）：
   extends BaseMapper<MarketIndex>

4. DTO MarketIndexView.java：
   code, name, point, changeAmount, changePercent, updateTime

5. MarketController.java（controller 包下）：
   @RestController @RequestMapping("/api/market")
   
   @GetMapping("/indices")
   public Result<List<MarketIndexView>> getMarketIndices() { ... }

6. MarketService + MarketServiceImpl：
   - getMarketIndices()：查询 t_market_index 表全部记录
   - syncMarketIndices()：调用 AKShare 同步指数数据

7. 在 JwtInterceptor.java 的公开路径列表中添加 /api/market/**

8. AKShare Python 脚本扩展：
   在 backend/scripts/akshare_sync.py 中添加 sync_market_indices 函数，
   调用 ak.stock_zh_index_spot_em() 获取数据并输出 JSON。

9. 定时任务（在 MarketDataScheduler 中新增或创建独立 Scheduler）：
   交易日每 30 分钟同步一次（cron: "0 */30 9-15 * * MON-FRI"）

【前端修改】

10. src/api/market.js（新建）：
    import apiClient from './client.js'
    import { canUseDevFallback } from './dev-fallback.js'
    
    export async function getMarketIndices() {
      try { return await apiClient.get('/market/indices') }
      catch (error) {
        if (canUseDevFallback(error)) return [
          { code: '000001', name: '上证指数', point: 3150.00, changePercent: 0.5 },
          // ... 更多默认值
        ]
        throw error
      }
    }

11. src/components/home/MarketStrip.vue：
    - 导入 getMarketIndices，onMounted 中调用
    - 将硬编码替换为 API 数据
    - 保留硬编码作为 loading/fallback 状态

【不要做】
- 不要修改已有的 MarketDataSyncService（它负责股票数据，不是指数数据）
- 恒生指数如果 AKShare 不支持，暂时返回 null 即可
```
********************************************************************************************************************************
********************************************************************************************************************************
********************************************************************************************************************************
********************************************************************************************************************************
********************************************************************************************************************************
********************************************************************************************************************************
********************************************************************************************************************************
********************************************************************************************************************************




请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S3-02：热门板块接口（后端全栈）

```
【任务】GAP-H05：新建热门板块接口。

【背景】
前端 BentoGrid.vue 的"今日热门板块"区域使用硬编码 sectors 数组。
AKShare 提供 stock_board_industry_name_em() 和 stock_board_industry_cons_em() 
可获取行业板块行情。

【后端修改】

1. Flyway 迁移脚本（版本号在 S3-01 基础上 +1）：
   CREATE TABLE IF NOT EXISTS t_sector_hot (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     sector_name VARCHAR(50) NOT NULL COMMENT '板块名称',
     change_percent DOUBLE COMMENT '涨跌幅(%)',
     turnover_amount DOUBLE COMMENT '成交额(亿)',
     leading_stock VARCHAR(50) COMMENT '领涨股',
     stock_count INT COMMENT '成分股数量',
     trade_date DATE NOT NULL COMMENT '交易日',
     sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
     UNIQUE KEY uk_sector_date (sector_name, trade_date)
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

2. 实体、Mapper、DTO（同 S3-01 模式）

3. MarketController 新增端点：
   @GetMapping("/sectors/hot")
   public Result<List<SectorHotView>> getHotSectors(
       @RequestParam(required = false) String date,
       @RequestParam(defaultValue = "5") Integer limit) { ... }

4. 同步任务：交易日 15:30 后同步一次

5. JwtInterceptor 已在 S3-01 中放行 /api/market/**

【前端修改】

6. src/api/market.js 新增：
   export async function getHotSectors(limit = 5) { ... }

7. src/components/home/BentoGrid.vue：
   - onMounted 调用 getHotSectors
   - 替换硬编码 sectors 数组

【不要做】
- 不要在首次加载时阻塞页面渲染——用 loading 状态和默认数据过渡
```

---

## 四、Sprint 4：内容与通知体系（P2 优先级）

请先列出你将要修改的所有文件和方法，确认后再开始写代码  
### PROMPT-S4-01：财经快讯接口（后端全栈）

```
【任务】GAP-H03：新建财经快讯接口，从 AKShare 获取财经新闻。

【背景】
AKShare 提供 stock_news_em() 可获取东方财富财经快讯。
前端 Sidebar.vue 和 HomeView.vue 需要展示新闻流。

【后端修改】

1. Flyway 迁移脚本：
   CREATE TABLE IF NOT EXISTS t_financial_news (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     title VARCHAR(500) NOT NULL,
     content TEXT,
     source VARCHAR(100),
     publish_time DATETIME,
     url VARCHAR(500),
     sync_time DATETIME DEFAULT CURRENT_TIMESTAMP,
     INDEX idx_publish_time (publish_time)
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

2. 实体 FinancialNews、Mapper、DTO FinancialNewsView

3. 新建 NewsController.java：
   @RestController @RequestMapping("/api/news")
   
   @GetMapping("/financial")
   public Result<PageResult<FinancialNewsView>> getFinancialNews(
       @RequestParam(required = false) String keyword,
       @RequestParam(defaultValue = "1") Integer page,
       @RequestParam(defaultValue = "10") Integer size) { ... }

4. NewsService + NewsServiceImpl

5. JwtInterceptor 公开路径增加 /api/news/**

6. AKShare 脚本扩展：sync_financial_news 函数
   定时任务：交易日每 2 小时同步

【前端修改】

7. src/api/news.js（新建）
8. Sidebar.vue：替换 newsList 硬编码

【不要做】
- 不要存储超过 7 天的新闻（定期清理或按日期分区）
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-S4-02：通知系统（后端全栈）

```
【任务】GAP-N01 + GAP-N02：新建通知系统。

【背景】
前端 AppHeader.vue 有通知 Popover，当前仅静态引导文案。
需要完整的通知 CRUD 体系。

【后端修改】

1. Flyway 迁移脚本：
   CREATE TABLE IF NOT EXISTS t_notification (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     user_id BIGINT NOT NULL,
     type VARCHAR(50) NOT NULL COMMENT 'report_ready/sync_complete/price_alert/system',
     title VARCHAR(200) NOT NULL,
     content TEXT,
     is_read TINYINT(1) DEFAULT 0,
     create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
     INDEX idx_user_unread (user_id, is_read, create_time)
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

2. 实体 Notification、Mapper、DTO NotificationView

3. NotificationController.java：
   @RestController @RequestMapping("/api/notifications")
   
   @GetMapping
   public Result<PageResult<NotificationView>> list(
       @RequestParam(defaultValue = "1") Integer page,
       @RequestParam(defaultValue = "10") Integer size,
       @RequestParam(required = false) Boolean unreadOnly,
       HttpServletRequest request) { ... }
   
   @PatchMapping("/{id}/read")
   public Result<Void> markAsRead(@PathVariable Long id, HttpServletRequest request) { ... }
   
   @GetMapping("/unread-count")
   public Result<Integer> getUnreadCount(HttpServletRequest request) { ... }

4. NotificationService：
   - list(userId, page, size, unreadOnly)
   - markAsRead(userId, notificationId)
   - getUnreadCount(userId)
   - createNotification(userId, type, title, content) — 供其他服务调用

5. 在 ResearchServiceImpl.saveReport() 末尾调用：
   notificationService.createNotification(userId, "report_ready", 
       stockName + " 研报已保存", "您的研报快照已成功保存");

【前端修改】

6. src/api/notification.js（新建）
7. src/stores/notification.js（新建）：
   state: notifications[], unreadCount, loading
   actions: fetchNotifications, markAsRead, fetchUnreadCount
8. AppHeader.vue 通知 Popover：
   - onMounted 调用 fetchUnreadCount
   - 点击铃铛展开时调用 fetchNotifications
   - 显示通知列表，点击标记已读
   - 铃铛图标旁显示未读计数红点

【不要做】
- 不要实现 WebSocket 推送（先用轮询，后续再优化）
- 不要在非登录接口中触发通知创建
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-S4-03：搜索研报 Tab（后端 + 前端）

```
【任务】GAP-S05：搜索页面研报 Tab 接入真实数据。

【背景】
现有 GET /api/research/reports 面向登录用户查看自己保存的研报。
搜索页的"研报"Tab 需要能按关键词搜索所有用户公开的研报摘要。

决策：本阶段不开放公共研报搜索，而是搜索当前用户已保存的研报。

【后端修改】
无需新增接口。现有 GET /api/research/reports 已支持 keyword 参数
（ResearchServiceImpl 中 keyword 会匹配 stockCode、stockName、summary）。

【前端修改】

1. src/views/SearchResultsView.vue：
   a. 导入 getResearchReports：import { getResearchReports } from '@/api/research.js'
   b. 新增响应式状态：
      const reportResults = ref([])
      const reportTotal = ref(0)
      const reportLoading = ref(false)
   c. 在 search 执行后（且用户已登录），同步搜索研报：
      if (userStore.isLoggedIn && keyword) {
        reportLoading.value = true
        try {
          const res = await getResearchReports({ keyword, page: 1, size: 5 })
          reportResults.value = res?.records || []
          reportTotal.value = res?.total || 0
        } catch(e) { reportResults.value = [] }
        finally { reportLoading.value = false }
      }
   d. "研报" Tab 的计数改为动态：
      研报({{ reportTotal }})
   e. 研报 Tab 内容区展示搜索结果列表：
      研报标题、股票名、年份、摘要、创建时间，点击跳转 /reports

【不要做】
- 不要创建新的后端端点
- 不要修改现有 research API 的权限模型
```

---

## 五、Sprint 5：用户体验与持久化（P2-P3 优先级）

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-S5-01：偏好设置持久化（全栈）

```
【任务】GAP-H07 + GAP-N03：新建偏好设置接口和前端持久化。

【后端修改】

1. Flyway 迁移脚本：
   CREATE TABLE IF NOT EXISTS t_user_preference (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     user_id BIGINT NOT NULL UNIQUE,
     compact_mode TINYINT(1) DEFAULT 0,
     chart_preference VARCHAR(50) DEFAULT 'line',
     update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

2. 实体 UserPreference、Mapper

3. DTO：
   UserPreferenceView: compactMode(Boolean), chartPreference(String), updateTime
   UserPreferenceRequest: compactMode(Boolean), chartPreference(String)

4. UserController 新增端点：
   @GetMapping("/preferences")
   public Result<UserPreferenceView> getPreferences(HttpServletRequest request) { ... }
   
   @PutMapping("/preferences")
   public Result<Void> updatePreferences(@RequestBody @Valid UserPreferenceRequest req, HttpServletRequest request) { ... }

5. UserService 新增方法实现

【前端修改】

6. src/api/user.js 新增：getPreferences(), updatePreferences(data)
7. Navbar.vue / AppHeader.vue：
   - 设置按钮点击打开设置面板
   - 读取/保存偏好到后端
   - 移除"暂未接入后端"的 tooltip
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-S5-02：研报草稿服务端化（全栈）

```
【任务】GAP-U03：将研报草稿从 localStorage 迁移到服务端。

【后端修改】

1. Flyway 迁移脚本：
   CREATE TABLE IF NOT EXISTS t_research_draft (
     id BIGINT AUTO_INCREMENT PRIMARY KEY,
     user_id BIGINT NOT NULL,
     title VARCHAR(200) NOT NULL,
     stock_code VARCHAR(20),
     content TEXT,
     source VARCHAR(50) DEFAULT 'manual',
     status VARCHAR(20) DEFAULT 'draft' COMMENT 'draft/published',
     create_time DATETIME DEFAULT CURRENT_TIMESTAMP,
     update_time DATETIME DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
     INDEX idx_user_status (user_id, status)
   ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

2. 实体 ResearchDraft、Mapper

3. DTO：
   ResearchDraftRequest: title, stockCode, content, source
   ResearchDraftView: id, title, stockCode, content, source, status, createTime, updateTime

4. ResearchController 新增端点：
   @PostMapping("/drafts")
   @GetMapping("/drafts")
   @GetMapping("/drafts/{id}")
   @PutMapping("/drafts/{id}")
   @DeleteMapping("/drafts/{id}")

5. ResearchService 新增相关方法

【前端修改】

6. src/api/research.js 新增草稿 CRUD 函数
7. UserCenterView.vue：
   - "创建研报"改为调用 POST /api/research/drafts
   - 草稿列表从 localStorage 改为 API 拉取
   - 保留 localStorage 作为离线降级
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-S5-03：数据导入功能（全栈）

```
【任务】GAP-U02：新建批量数据导入接口。

【后端修改】

1. UserController 新增端点：
   @PostMapping("/import")
   public Result<Map<String, Object>> importData(
       @RequestParam("file") MultipartFile file,
       @RequestParam(defaultValue = "favorites") String type,
       HttpServletRequest request) { ... }

2. UserService 新增 importFavorites(userId, file) 方法：
   a. 仅支持 CSV 格式，首行为 header（stockCode, stockName）
   b. 最大行数 200，文件大小限制 1MB
   c. 逐行校验 stockCode 格式（6位数字）
   d. 批量调用 addFavorite 添加（跳过已存在的）
   e. 返回 { total: 导入总数, success: 成功数, skipped: 跳过数, errors: 错误详情 }

3. application.yml 增加文件上传配置：
   spring.servlet.multipart.max-file-size: 1MB
   spring.servlet.multipart.max-request-size: 1MB

【前端修改】

4. src/api/user.js 新增：
   export async function importUserData(file, type = 'favorites') {
     const formData = new FormData()
     formData.append('file', file)
     formData.append('type', type)
     return apiClient.post('/user/import', formData, {
       headers: { 'Content-Type': 'multipart/form-data' }
     })
   }

5. UserCenterView.vue：
   - "导入数据"按钮触发 <input type="file" accept=".csv">
   - 选择文件后调用 importUserData
   - 显示导入结果（成功/跳过/失败计数）

【不要做】
- 不要支持 Excel 格式（本阶段仅 CSV）
- 文件不要存储到磁盘——解析完内存中的数据后即丢弃文件
```

---

## 六、单独执行的修复类提示词
请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-FIX-01：选股器字段名映射修复（前端）

```
【任务】修复前端 ScreenerView.vue 字段名与后端不一致的问题。

【问题】
前端表格中使用 stock.revenueGrowth 展示营收增速，但后端返回字段名是 yoyRevenue。
前端表格中使用 stock.price，后端在 PROMPT-S1-01 完成前不返回此字段。

【修改】
src/views/ScreenerView.vue 中：

1. 将所有 stock.revenueGrowth 替换为 stock.yoyRevenue
2. 将表头"营收增长 (%)" 对应的 <td> 改为：
   <td>{{ stock.yoyRevenue != null ? stock.yoyRevenue.toFixed(2) : '--' }}</td>
3. stock.price 显示为：
   <td>{{ stock.price != null ? stock.price.toFixed(2) : '--' }}</td>
4. stock.change 显示为：
   <td :class="stock.change >= 0 ? 'text-success' : 'text-danger'">
     {{ stock.change != null ? (stock.change >= 0 ? '+' : '') + stock.change.toFixed(2) + '%' : '--' }}
   </td>

同时检查 src/constants/figma-mock.js 中 stockUniverse 的字段名，
如果有 revenueGrowth 字段，在 src/api/stock.js 的 devStocks 映射中已做了
yoyRevenue: Number(stock.revenueGrowth || 0) 转换，这个不需要修改。

【不要做】
- 不要修改后端 DTO 字段名
- 不要修改 mock 数据文件
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-FIX-02：清理系统状态冗余路径（后端）

```
【任务】GAP-B10：统一系统状态接口路径，废弃冗余入口。

【背景】
当前存在两个功能完全相同的端点：
- GET /api/admin/system/sync-status（AdminSystemController.java）
- GET /api/system/sync-status（SystemController.java）
前端仅使用 /api/admin/system/sync-status。

【修改】
1. 在 SystemController.java 的 getSyncStatus 方法上添加 @Deprecated 注解
2. 在 Swagger @Operation 中注明："已废弃，请使用 /api/admin/system/sync-status"
3. 不要删除该 Controller（保持向后兼容）

【不要做】
- 不要删除 SystemController.java
- 不要修改 AdminSystemController.java
```

---

## 七、验证与测试提示词
请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-TEST-01：为新增接口编写单元测试

```
【任务】为 Sprint 1-2 新增/修改的后端接口编写单元测试。

【要求】
参考项目现有的测试文件风格：
- backend/src/test/java/com/financial/assistant/controller/V2ApiIntegrationTest.java
- backend/src/test/java/com/financial/assistant/service/StockServicePropertyTest.java

为以下接口编写测试：

1. StockServiceImpl.enrichWithLatestMetrics — 验证 price 字段填充：
   a. 有 QuoteSnapshot 数据时，price 应等于 closePrice
   b. 无 QuoteSnapshot 数据时，price 应为 null
   c. 验证 change, pe, pb, marketCap 同时填充

2. StockScreenerQuery 新增参数验证：
   a. minPe/maxPe 传合法值时筛选正确
   b. market = "创业板" 时只返回创业板股票
   c. 参数为空时不影响筛选（向后兼容）

3. FavoriteView 字段扩展验证：
   a. getFavorites 返回的 FavoriteView 包含 industry, price, change, marketCap
   b. 关联表无数据时字段为 null 不报错

4. 搜索接口分页验证：
   a. 传 page=1, size=5 时返回正确分页
   b. keyword+industry 组合筛选

【测试配置】
- 使用 @SpringBootTest
- 使用 application-test.yml 配置（H2 或现有 test profile）
- Mock 外部依赖（AkshareCliClient）
```

请先列出你将要修改的所有文件和方法，确认后再开始写代码
### PROMPT-TEST-02：前端冒烟测试清单

```
【任务】列出所有改动的前端冒烟测试步骤，供人工验证。

请为以下页面生成测试用例清单（格式：页面 → 操作 → 预期结果）：

1. 选股器页面 (/screener)：
   - 输入 PE 范围 10-30 → 点击刷新 → 结果表中所有股票 PE 在 10-30 之间
   - 切换"创业板" → 刷新 → 结果中只有 300 开头的股票
   - 点击表头"ROE" → 结果按 ROE 降序排列，再次点击 → 升序
   - 翻到第 2 页 → 数据正确，总数不变
   - 验证"营收增长"列显示 yoyRevenue 数据而非 undefined

2. 股票详情页 (/stock/600519)：
   - 加载后顶部应显示最新股价（非空）
   - AI 快速解读区域应显示内容或 loading 状态
   - 登录后应显示"我的研究笔记"区域
   - 输入笔记内容 → 保存 → 刷新页面 → 笔记仍在

3. 首页 (/)：
   - 登录后侧边栏应显示用户真实自选股
   - 未登录时显示默认推荐股票
   - 精选研报区域：登录且有研报时显示真实研报

4. 搜索页 (/search?q=贵州)：
   - 研报 Tab 应显示匹配数量（非固定 0）
   - 登录后研报 Tab 展示搜索结果

不需要写代码，只需要生成可复制到测试文档的测试步骤。
```

---

## 八、提示词使用策略

```
【给 Codex / GPT-5.4 的使用建议】

1. 执行顺序：严格按 Sprint 编号顺序执行，Sprint 内的 prompt 有依赖关系：
   S1-01 → S1-02 → S1-03 → S1-04（后端先行，前端跟进）
   S2-01 依赖 S1-02
   S3-01/S3-02 独立可并行

2. 每次会话开始先发送"全局系统提示词"，然后发送具体 PROMPT。

3. 如果单个 PROMPT 改动量太大（超过 5 个文件），可以告诉模型：
   "先只做后端部分，前端在下一轮做。"

4. 每完成一个 PROMPT，运行：
   - 后端：mvn compile（验证编译通过）
   - 前端：npm run build（验证构建通过）
   - 如果有测试：mvn test

5. Flyway 迁移脚本版本号：
   执行前先检查 backend/src/main/resources/db/migration/ 下最新版本号，
   新脚本版本号 = 最新版本号 + 1。

6. 环境变量：
   新增的后端接口如果需要环境变量，同步更新：
   - .env.example
   - .env.production.example
   - docker-compose.yml 的 backend.environment 部分
```
