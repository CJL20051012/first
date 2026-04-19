# 金融投研助手 v2

一个面向 A 股研究场景的前后端一体化项目。
当前版本已经从可运行的 v1 升级为更完整的 v2：不仅能查单股、做对比，还补上了智能选股、研究报告中心、观察池、系统状态页、同步任务日志、分页接口、缓存降级与持续集成。

## 技术栈

- 前端：Vue 3、Vite、Pinia、Element Plus、ECharts、Vitest
- 后端：Spring Boot 3、MyBatis Plus、Flyway、Redis、JWT、Knife4j
- 部署：Docker Compose、Nginx、MySQL 8、Redis 7
- 数据源：AKShare

## v2 主要能力

- 智能选股页：按行业、ROE、资产负债率、营收同比、净利同比、综合因子评分、关键词、排序字段组合筛选
- 个股研究工作台：更多指标卡片、可切换的趋势图指标组、真实模式按需补齐财务趋势、AI 解读、结构化研究报告、因子评分与数据质量提示
- 研究报告中心：生成报告、保存快照、按代码/名称/摘要检索、导出 Markdown、导出打印友好 HTML
- 专业对比页：按年度对比、指标差值、优劣标记、三段式 AI 结论
- 研究空间：观察池备注、标签、研究状态，收藏/历史/报告分页展示
- 系统状态页：展示 warmup、股票基础信息、行情、财报同步任务状态、最近日志、数据覆盖与质量告警
- 工程增强：分页统一结构、事务、结构化日志、Redis 缓存降级、Flyway 新表迁移、GitHub Actions CI、可配置外部 AI Provider 与模板 fallback

## 目录说明

- `src/`：前端源码
- `backend/`：Spring Boot 后端
- `deploy/`：预检查、构建与冒烟脚本
- `docs/`：部署、发布、架构与答辩材料
- `.github/workflows/ci.yml`：持续集成

## 本地开发

### 1. 前端依赖安装

在 Windows PowerShell 下请统一使用 `npm.cmd`，避免 `npm.ps1` 执行策略问题。

```powershell
npm.cmd install
```

### 2. 前端启动

```powershell
npm.cmd run dev
```

### 3. 前端测试

```powershell
npm.cmd run test:unit
```

### 4. 前端构建

```powershell
npm.cmd run build
```

### 5. 后端启动

开发时推荐从 `backend` 目录执行：

```powershell
Set-Location backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mock
```

真实数据模式请改为：

```powershell
Set-Location backend
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=prod
```

### 6. 后端测试

```powershell
Set-Location backend
.\mvnw.cmd clean test -q
```

## Docker 部署

### 1. 复制生产环境模板

```powershell
Copy-Item .env.production.example .env.production
```

至少确认这些变量已经修改：

- `JWT_SECRET`
- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- 如需接入 DeepSeek：`APP_AI_PROVIDER=deepseek`、`APP_AI_BASE_URL`、`APP_AI_API_KEY`、`APP_AI_MODEL`；未配置 Key 时会回退模板分析

### 2. 运行预检查

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
```

### 3. 启动服务

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\build-backend.ps1 -SkipTests
docker compose --env-file .env.production up -d --build
```

### 4. 运行冒烟测试

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

## 常用地址

- 前端：首页 `http://localhost:8088`
- 后端健康检查：`http://localhost:8080/actuator/health`
- Knife4j：`http://localhost:8080/doc.html`

## CI

GitHub Actions 会固定执行：

- `npm.cmd run test:unit`
- `npm.cmd run build`
- `mvn -B clean test -q`（工作目录：`backend`）
- `docker compose config -q`

## 关键接口

- `GET /api/stock/screener`
- `GET /api/research/report/{code}?year=2024`
- `POST /api/research/report/save`
- `GET /api/research/reports?page=1&size=20&keyword=600519`
- `GET /api/research/reports/{id}`
- `GET /api/admin/system/sync-status`（需管理员）
- `GET /api/user/favorites?page=1&size=20`
- `GET /api/user/history?page=1&size=20`

## 交付与答辩材料

可直接查看：

- [部署说明](./docs/deployment.md)
- [发布清单](./docs/release-checklist.md)
- [交付范围与审查清单](./docs/delivery-scope.md)
- [系统架构](./docs/architecture.md)
- [答辩提纲](./docs/demo-outline.md)

## 当前限制

- 聚焦 A 股 6 位代码，不扩展港股、美股
- 真实模式下详情页首次遇到缺失财务趋势时，会按股票代码实时拉取 AKShare 公开财报并落库；拉取失败时只提示缺失，不伪造数据
- AI 默认采用模板分析；生产环境可配置 DeepSeek provider，失败或未配置 Key 时自动回退模板分析
- 默认部署方式仍为单机 Docker Compose，适合作品集展示、课程答辩和中小规模演示
