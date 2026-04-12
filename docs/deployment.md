# 部署说明

## 首次部署

1. 在项目根目录复制 [.env.production.example](D:\马士兵\Project\First\.env.production.example) 为 `.env.production`
2. 打开 `.env.production`，至少填写以下变量：
   - `JWT_SECRET`
   - `MYSQL_PASSWORD`
   - `MYSQL_ROOT_PASSWORD`
3. 执行：

```powershell
docker compose --env-file .env.production up -d --build
```

4. 检查服务状态：

```powershell
docker compose ps
docker compose logs backend --tail=200
```

5. 验证健康检查：

```powershell
curl http://localhost:8080/actuator/health
```

健康检查返回中可重点关注 `components.marketData.details.syncStatus`，里面会展示：

- `warmup`
- `stock-basics`
- `quotes`
- `financial-reports`

每项都会带最近一次运行状态、开始时间、成功时间、失败时间和最近错误信息。

6. 打开前端：
   - `http://localhost:8088`

在正式执行 `docker compose up` 之前，也可以先跑一遍环境自检：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
```

## 生产环境变量说明

### 必填项

- `JWT_SECRET`
- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`

### 常用项

- `MYSQL_DATABASE`
- `MYSQL_USER`
- `MYSQL_PORT`
- `REDIS_PUBLIC_PORT`
- `BACKEND_PORT`
- `FRONTEND_PORT`
- `CORS_ALLOWED_ORIGINS`
- `APP_WATCHLIST`
- `APP_SYNC_STARTUP_ENABLED`
- `APP_SYNC_STOCK_BASICS_CRON`
- `APP_SYNC_QUOTE_CRON`
- `APP_SYNC_FINANCIAL_CRON`
- `APP_SYNC_FINANCIAL_YEARS`

### AKShare 相关

- `AKSHARE_PYTHON_COMMAND`
- `AKSHARE_TIMEOUT_MILLIS`

当前首版真实数据源为 AKShare，不再需要 Tushare token。

## 上线后验收

建议按下面顺序检查：

1. 打开首页，确认页面能正常渲染
2. 注册一个新用户并登录
3. 搜索 `600519`
4. 打开详情页并切换年份
5. 对比 `600519` 和 `000858`
6. 执行 AI 解读
7. 添加收藏并进入个人中心查看收藏和历史记录
8. 访问 `/actuator/health`，确认返回 `UP`

如果你想把这套检查自动化，可以直接执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

## 本项目已验证通过的 smoke 项

当前环境已经手工验证通过以下链路：

- 前端首页可访问
- 后端健康检查返回 `UP`
- 用户注册、登录成功
- `600519` 搜索、详情、财务趋势、按年财务数据可返回
- `600519` 对比 `000858` 可返回对比分析和雷达图数据
- AI 模板解读可返回内容
- 收藏与历史记录可持久化

## 常见问题

### MySQL 容器启动失败

如果日志提示端口冲突，请检查本机是否已有 MySQL 占用 `3306`。当前默认示例已经把外部端口映射为 `3307`，如需调整请修改 `.env.production` 中的端口配置。

### 后端启动了但没有股票数据

先检查：

```powershell
docker compose logs backend --tail=200
docker compose exec mysql mysql -uroot -p你的root密码 -e "USE financial_assistant; SELECT COUNT(*) FROM t_stock_basic;"
```

如果是首次同步失败，可重启后端容器再次触发启动预热：

```powershell
docker compose restart backend
```

### AKShare 行情源偶发失败

AKShare 部分行情接口依赖外部公开站点，偶尔会出现单只股票请求超时或网络波动。当前服务已经做了容错处理：

- 单只股票失败时会跳过该条
- 已有行情快照会保留
- 不会因为单只股票失败导致后端整体启动失败

### 需要清空并重建数据

```powershell
docker compose down
docker volume rm first_mysql-data first_redis-data
docker compose --env-file .env.production up -d --build
```

如果你的 Compose 项目名不是默认的 `first`，请把卷名替换成实际名称。

## 回滚

如果新版本有问题，最简单的回滚方式是：

1. 切回上一版稳定代码
2. 重新执行：

```powershell
docker compose --env-file .env.production up -d --build
```

MySQL 和 Redis 数据卷会保留，因此回滚时不会丢失用户数据和已经同步的真实数据。
