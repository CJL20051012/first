# 极简操作说明

这份说明只保留你后面最常用的命令和地址。

## 当前有效配置

项目当前已经使用：

- 真实数据源：AKShare
- MySQL root 密码：已写入 `.env.production`
- 业务库用户密码：已写入 `.env.production`
- JWT 密钥：已写入 `.env.production`

如果后面忘了具体值，直接查看：

[`D:\马士兵\Project\First\.env.production`](D:\马士兵\Project\First\.env.production)

## 启动项目

在项目根目录执行：

```powershell
docker compose --env-file .env.production up -d --build
```

## 停止项目

```powershell
docker compose down
```

## 查看服务状态

```powershell
docker compose ps
```

## 查看后端日志

```powershell
docker compose logs backend --tail=200
```

## 预检查

上线前先执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
```

## 烟测

启动完成后执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

## 访问地址

- 前端：`http://localhost:8088`
- 后端健康检查：`http://localhost:8080/actuator/health`

## 健康检查看什么

重点确认：

- 顶层 `status = UP`
- `components.marketData.status = UP`
- `components.marketData.details.dataSource = akshare`
- `components.marketData.details.syncStatus.warmup.state = SUCCESS`

## 如果要彻底重建数据库

这会清空当前本地 MySQL 和 Redis 数据：

```powershell
docker compose down
docker volume rm first_mysql-data first_redis-data
docker compose --env-file .env.production up -d --build
```

## 如果只想重新触发一次启动预热

```powershell
docker compose restart backend
```
