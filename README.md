# 财报智能解读助手

一个前后端分离的股票财报分析项目。前端基于 Vue 3 + Vite，后端基于 Spring Boot 3。当前首版上线目标是单机 Docker Compose，真实数据源已经切换为 AKShare。

## 技术栈

- 前端：Vue 3、Vue Router、Pinia、Element Plus、ECharts、Vitest
- 后端：Spring Boot 3、MyBatis Plus、Flyway、Redis、JWT
- 部署：Docker Compose、Nginx、MySQL 8、Redis 7
- 数据源：AKShare

## 当前能力

- 首页、搜索、详情、对比、登录、个人中心已经接通前后端 API
- 后端保留 `mock` 模式用于离线开发，同时支持 `real` 模式接入真实股票和财务数据
- 启动时会自动执行数据库迁移，并在真实模式下进行最小热数据同步
- 提供 `/actuator/health` 用于容器健康检查和部署验收
- `/actuator/health` 会额外返回 `syncStatus`，展示 `warmup`、`stock-basics`、`quotes`、`financial-reports` 最近一次执行状态
- 当前 v1 范围只支持 A 股 6 位代码

## 本地开发

### 前端

1. 安装依赖：`npm install`
2. 复制环境变量：`.env.example` -> `.env.development`
3. 启动开发服务：`npm run dev`

默认前端地址：`http://localhost:5173`

### 后端

#### Mock 模式

1. 进入 [backend](D:\马士兵\Project\First\backend)
2. 运行：`mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mock`

`mock` 模式使用内存 H2，适合离线开发或只联调页面。

#### Real 模式

1. 准备 MySQL 和 Redis
2. 复制 [backend/.env.example](D:\马士兵\Project\First\backend\.env.example)
3. 填写 `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`、`JWT_SECRET`
4. 确保本机 Python 可用，并能安装 `akshare`
5. 在 [backend](D:\马士兵\Project\First\backend) 目录运行：`mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=dev`

默认后端地址：`http://localhost:8080`

## 环境变量

### 前端

- `VITE_API_BASE_URL`：后端 API 前缀，开发环境默认 `http://localhost:8080/api`
- `VITE_COMPARE_API_MODE`：`real` 或 `mock`

### 后端

- `SPRING_PROFILES_ACTIVE`：`mock`、`dev`、`prod`、`test`
- `APP_DATA_MODE`：`mock` 或 `real`
- `DB_URL`、`DB_USERNAME`、`DB_PASSWORD`
- `REDIS_HOST`、`REDIS_PORT`、`REDIS_PASSWORD`
- `JWT_SECRET`
- `CORS_ALLOWED_ORIGINS`
- `AKSHARE_PYTHON_COMMAND`
- `AKSHARE_TIMEOUT_MILLIS`
- `APP_WATCHLIST`
- `APP_SYNC_*`

## 测试与构建

### 前端

- 单元测试：`npm run test`
- 仅执行单测：`npm run test:unit`
- 构建：`npm run build`
- Lint：`npm run lint`

### 后端

- 测试：`backend\\mvnw.cmd test`
- 编译：`backend\\mvnw.cmd -q -DskipTests compile`
- 格式检查：`backend\\mvnw.cmd spotless:check`

## Docker Compose 启动

1. 复制 [.env.production.example](D:\马士兵\Project\First\.env.production.example) 为 `.env.production`
2. 至少填写：
   - `JWT_SECRET`
   - `MYSQL_PASSWORD`
   - `MYSQL_ROOT_PASSWORD`
3. 运行：`docker compose --env-file .env.production up -d --build`
4. 访问：
   - 前端：`http://localhost:8088`
   - 后端健康检查：`http://localhost:8080/actuator/health`

更详细的部署、回滚和验收步骤见 [docs/deployment.md](D:\马士兵\Project\First\docs\deployment.md)。
上线前逐项核对可参考 [docs/release-checklist.md](D:\马士兵\Project\First\docs\release-checklist.md)。
日常自己操作时可直接看 [docs/quick-ops.md](D:\马士兵\Project\First\docs\quick-ops.md)。

部署后可直接运行：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

前一个脚本做环境与配置自检，后一个脚本验证首页、健康检查、匿名搜索、详情、对比、注册登录、收藏和历史记录主流程。

## 已验证的真实数据结果

当前 Docker 环境下已经验证通过：

- AKShare 启动预热同步成功
- 股票基础表已同步约 5500 条 A 股记录
- 观察列表财务数据和行情快照可正常入库
- 登录、搜索、详情、财务趋势、对比、AI 模板解读、收藏、历史记录主流程可用

## 当前注意项

- `/api/**` 当前统一走 JWT 拦截，匿名访问搜索接口会返回 `401`
- AKShare 的部分行情源偶发波动时，系统会跳过失败股票并保留已有快照，不会阻断整体启动
- Vite 大包 warning 和前端 lint warning 仍属于后续优化项，不阻塞首版上线
