# 系统架构

## 总览

```mermaid
flowchart LR
    User["用户 / 答辩评委"] --> Frontend["Vue 3 + Vite + Pinia 前端"]
    Frontend --> Backend["Spring Boot 3 API"]
    Backend --> MySQL["MySQL 8"]
    Backend --> Redis["Redis 7"]
    Backend --> AKShare["AKShare 数据源"]
    Backend --> Logs["同步任务日志 / 系统状态 DTO"]
```

## 前端模块

- 首页：展示平台能力与市场观察池
- 搜索页：支持防抖搜索、空态、错误态
- 智能选股页：组合条件筛选、分页、综合因子评分与指标解释
- 个股详情页：指标卡片、趋势图、真实模式按需补齐财务趋势、AI 解读、结构化报告、因子评分和数据质量提示
- 对比页：年度切换、指标优劣标记、三段式 AI 结论
- 研究空间：观察池、历史、报告快照、同步摘要
- 系统状态页：同步任务状态、日志展示、数据覆盖与质量告警

## 后端模块

- `StockController`：列表、详情、趋势、搜索、筛选
- `CompareController`：指标对比、雷达图、AI 对比分析
- `ResearchController`：报告生成、保存、检索、列表、快照详情、观察池备注
- `UserController`：登录、注册、观察池分页、历史分页
- `SystemController`：同步状态 DTO

## 数据表

- `t_stock_basic`：股票基础信息
- `t_financial_report`：财报数据
- `t_quote_snapshot`：行情快照
- `t_favorite`：收藏/观察池基础记录
- `t_search_history`：搜索历史
- `t_research_note`：观察池标签、备注、研究状态
- `t_report_snapshot`：结构化报告快照
- `t_sync_job_log`：同步任务运行日志

## 关键设计

- 收藏与历史以后端为唯一真实来源
- 统一分页结构为 `PageResult<T>`
- Redis 仅作为缓存层，失效时接口降级回源
- 研究报告支持“生成 -> 保存快照 -> 导出”
- 系统状态页不直接依赖 `/actuator/health` 原始结构，而是读取后端专用 DTO
- 选股因子评分由后端统一计算，前端只展示综合分、分项分和缺失字段提示
- 真实模式下，财务趋势为空时由后端同步等待 AKShare 单股财报拉取，落库后本次请求直接返回；mock 模式不触发外部调用
- AI Provider 保留模板分析作为 fallback，外部 provider 通过配置开启，失败不阻断核心业务
