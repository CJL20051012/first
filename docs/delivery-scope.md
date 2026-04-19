# 交付范围与审查清单

本文档用于把当前大范围改动收敛成可审查、可演示、可部署的交付版本。默认目标是课程/作品集级别稳定交付，不继续扩大功能范围。

## 交付分组

- 后端能力：管理员账号初始化、管理员系统状态接口、DeepSeek/模板 AI Provider、真实模式财报按需补齐、同步状态与鉴权测试。
- 前端能力：真实 store/API 优先的首页、详情、对比、研报中心、选股、搜索、用户中心、系统状态页，以及明确的 loading/error/empty 状态。
- 部署配置：`.env.example`、`.env.production.example`、`docker-compose.yml`、`deploy/smoke-test.ps1`、README 和 docs 中的 admin、CORS、DeepSeek、Windows 命令说明。
- 测试资产：新增/更新的前端视图测试、Pinia/store 测试、后端 admin/AI/CORS/同步相关测试。
- 构建入口：根目录 `index.html` 是 Vite 必需入口，必须进入交付范围，不能被过程产物规则忽略。

## 必须重点审查

- 新增源码文件是否全部纳入交付：`AdminAccountInitializer`、`AdminSystemController`、`DeepSeekAIContentProvider`、`V3__admin_role_and_ai_provider.sql`、`WorkspaceSidebar`、`MiniSparkline`、`download/local-state` utils、Tailwind/PostCSS 配置。
- 生产页面不得 import `src/constants/figma-mock.js`；该文件只能作为开发演示资产或历史设计稿参考，不作为生产默认数据源。
- 系统状态入口统一为 `/api/admin/system/sync-status`；普通用户访问应被拒绝，冒烟脚本应使用管理员账号读取状态。
- `.env`、`.env.production`、截图、浏览器 profile、日志、`dist/`、`coverage/`、`node_modules/`、临时修复报告不进入交付范围。

## 路径级交付清单

### 后端提交

后端提交只包含运行时能力、数据库迁移和后端测试，不混入前端 UI 或发布文档：

```powershell
git add `
  backend/src/main/java/com/financial/assistant/common/AuthMessages.java `
  backend/src/main/java/com/financial/assistant/common/ErrorKeys.java `
  backend/src/main/java/com/financial/assistant/config/AdminAccountInitializer.java `
  backend/src/main/java/com/financial/assistant/config/AppAdminProperties.java `
  backend/src/main/java/com/financial/assistant/config/AppAiProperties.java `
  backend/src/main/java/com/financial/assistant/config/CorsConfig.java `
  backend/src/main/java/com/financial/assistant/controller/AdminSystemController.java `
  backend/src/main/java/com/financial/assistant/controller/SystemController.java `
  backend/src/main/java/com/financial/assistant/dto/ContentResponse.java `
  backend/src/main/java/com/financial/assistant/entity/User.java `
  backend/src/main/java/com/financial/assistant/provider/AIContentResult.java `
  backend/src/main/java/com/financial/assistant/provider/real/DeepSeekAIContentProvider.java `
  backend/src/main/java/com/financial/assistant/provider/real/ExternalAIContentProvider.java `
  backend/src/main/java/com/financial/assistant/provider/real/TemplateAIContentProvider.java `
  backend/src/main/java/com/financial/assistant/service/MarketDataSyncService.java `
  backend/src/main/java/com/financial/assistant/service/UserService.java `
  backend/src/main/java/com/financial/assistant/service/impl/AIServiceImpl.java `
  backend/src/main/java/com/financial/assistant/service/impl/CompareServiceImpl.java `
  backend/src/main/java/com/financial/assistant/service/impl/StockServiceImpl.java `
  backend/src/main/java/com/financial/assistant/service/impl/UserServiceImpl.java `
  backend/src/main/resources/application-test.yml `
  backend/src/main/resources/application.yml `
  backend/src/main/resources/db/migration/V3__admin_role_and_ai_provider.sql `
  backend/src/test/java/com/financial/assistant/config/AdminAccountInitializerTest.java `
  backend/src/test/java/com/financial/assistant/config/CorsConfigPropertyTest.java `
  backend/src/test/java/com/financial/assistant/controller/V2ApiIntegrationTest.java `
  backend/src/test/java/com/financial/assistant/provider/DeepSeekAIContentProviderTest.java `
  backend/src/test/java/com/financial/assistant/service/MarketDataSyncServiceTest.java `
  backend/src/test/java/com/financial/assistant/service/StockServicePropertyTest.java
```

### 前端提交

前端提交包含真实数据优先 UI、空态/错误态、mock 边界、Tailwind 入口和前端测试：

```powershell
git add `
  package.json `
  package-lock.json `
  scripts/clean-dist.mjs `
  vite.config.js `
  index.html `
  postcss.config.js `
  tailwind.config.js `
  src/App.vue `
  src/api/mock.js `
  src/api/system.js `
  src/components/AIPanel.vue `
  src/components/AppFooter.vue `
  src/components/AppHeader.vue `
  src/components/FinancialTrendPanel.vue `
  src/components/MiniSparkline.vue `
  src/components/StockCard.vue `
  src/components/StockSummaryPanel.vue `
  src/components/WorkspaceSidebar.vue `
  src/components/home `
  src/components/__tests__ `
  src/composables `
  src/constants/figma-mock.js `
  src/main.js `
  src/router `
  src/stores `
  src/styles `
  src/test `
  src/utils `
  src/views
```

### 交付提交

交付提交包含环境模板、Docker/部署脚本、文档、ignore 规则和本清单：

```powershell
git add `
  .env.example `
  .env.production.example `
  .gitignore `
  README.md `
  backend/Dockerfile.build `
  deploy/smoke-test.ps1 `
  docker-compose.yml `
  docs/architecture.md `
  docs/deployment.md `
  docs/quick-ops.md `
  docs/release-checklist.md `
  docs/delivery-scope.md
```

## 推荐审查顺序

1. 后端提交：admin seed、admin status、AI provider、同步补齐、数据库迁移和后端测试。
2. 前端提交：真实数据优先 UI、空态/错误态、生产页面 mock 边界、前端测试。
3. 交付提交：配置模板、Docker Compose、部署/发布文档、烟测脚本、ignore 规则和本交付清单。

## 验收命令

- `npm.cmd run lint`
- `npm.cmd run test:unit`
- `npm.cmd run build`
- `Set-Location backend; .\mvnw.cmd clean test`
- `docker compose config -q`
- `git diff --check`

## 已知残留

- `npm.cmd run lint` 仍有 Vue 格式 warning，但应保持 0 error。
- 部分前端单测仍有 Vue router injection warning，不影响通过结果；可作为后续测试环境清理任务单独处理。
- Docker Compose 全量启动和真实 AKShare 冒烟会写入容器/数据库状态，建议在提交前单独执行并记录结果。

## 排除项核对

- `git ls-files --others --exclude-standard` 只应看到待交付源码、配置入口和本文档；如果出现截图、报告、浏览器 profile、日志或构建产物，先更新 `.gitignore`，不要直接提交。
- `git status --short --ignored` 可用于抽查本地产物是否仍被忽略；不需要删除 ignored 文件。
- 每个提交完成后运行 `git diff --cached --check`，避免把尾随空白或 EOF 多余空行带入提交。
