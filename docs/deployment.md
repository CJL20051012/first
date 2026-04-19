# 部署说明

## 目标环境

- 单机 Docker Compose
- MySQL 8
- Redis 7
- 前端 Nginx 静态托管
- 后端 Spring Boot 3

## 第一次部署

### 1. 准备环境变量

```powershell
Copy-Item .env.production.example .env.production
```

至少修改以下内容：

- `JWT_SECRET`
- `MYSQL_PASSWORD`
- `MYSQL_ROOT_PASSWORD`
- `CORS_ALLOWED_ORIGINS`
- `APP_AI_PROVIDER` 默认为 `template`；如需 DeepSeek，再填写 `APP_AI_BASE_URL`、`APP_AI_API_KEY`、`APP_AI_MODEL`

### 2. 环境预检查

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
```

该脚本会检查：

- `.env.production` 是否存在
- Docker 是否可用
- 关键变量是否为空或仍为占位值
- 端口是否被占用

### 3. 启动容器

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\build-backend.ps1 -SkipTests
docker compose --env-file .env.production up -d --build
docker compose ps
```

预期状态：

- `mysql`：`healthy`
- `redis`：`healthy`
- `backend`：`healthy`
- `frontend`：`Up`

### 4. 健康与系统状态检查

```powershell
curl http://localhost:8080/actuator/health

$loginBody = @{ username = "your-admin"; password = "your-admin-password" } | ConvertTo-Json
$login = Invoke-RestMethod -Uri "http://localhost:8080/api/user/login" -Method Post -ContentType "application/json" -Body $loginBody
Invoke-RestMethod -Uri "http://localhost:8080/api/admin/system/sync-status" -Headers @{ Authorization = "Bearer $($login.data.token)" }
```

重点确认：

- Actuator 顶层 `status=UP`
- 管理员登录后 `/api/admin/system/sync-status` 可返回前端专用 DTO
- 同步任务状态里可看到 `warmup`、`stock-basics`、`quotes`、`financial-reports`
- 系统状态中可看到数据覆盖、最近成功同步时间、最近失败原因和数据质量提示
- 打开真实模式下某只缺失财报趋势的股票详情页时，后端会同步等待 AKShare 单股财报拉取；首次访问可能比已缓存股票更慢

### 5. 冒烟测试

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

## 建议发布顺序

1. 前端执行 `npm.cmd run test:unit`
2. 前端执行 `npm.cmd run build`
3. 后端执行 `Set-Location backend` 后运行 `.\mvnw.cmd clean test -q`
4. CI 后端执行 `mvn -B clean test -q`
5. 运行 `docker compose config -q`
6. 运行 `preflight-check.ps1`
7. 运行 `deploy/build-backend.ps1 -SkipTests` 生成后端 jar
8. 部署 Compose
9. 运行 `smoke-test.ps1`

## 常见问题

### 1. PowerShell 下 `npm` 无法执行

请统一使用 `npm.cmd`：

```powershell
npm.cmd run build
npm.cmd run test:unit
```

### 2. 中文路径导致乱码

建议：

- PowerShell 执行前运行 `chcp 65001`
- 编辑器与终端统一使用 UTF-8
- Maven、Node 命令尽量在项目根目录或 `backend` 目录直接运行

### 3. 后端启动后没有同步数据

优先查看：

```powershell
docker compose logs backend --tail=200
```

再查看系统状态页或：

```powershell
$loginBody = @{ username = "your-admin"; password = "your-admin-password" } | ConvertTo-Json
$login = Invoke-RestMethod -Uri "http://localhost:8080/api/user/login" -Method Post -ContentType "application/json" -Body $loginBody
Invoke-RestMethod -Uri "http://localhost:8080/api/admin/system/sync-status" -Headers @{ Authorization = "Bearer $($login.data.token)" }
```

### 4. 需要重新触发预热

```powershell
docker compose restart backend
```

### 5. 需要清空并重建数据

```powershell
docker compose down
docker volume rm first_mysql-data first_redis-data
docker compose --env-file .env.production up -d --build
```

如果 Compose 项目名不是默认值，请替换卷名。
