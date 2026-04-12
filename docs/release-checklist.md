# 上线前检查清单

## 1. 环境与配置

- 确认 Docker Desktop 已启动
- 确认 WSL 2 可正常工作
- 确认 `.env.production` 已存在
- 确认 `.env.production` 中不再包含 Tushare 配置
- 确认以下变量不是占位值：
  - `MYSQL_PASSWORD`
  - `MYSQL_ROOT_PASSWORD`
  - `JWT_SECRET`
- 确认 `AKSHARE_PYTHON_COMMAND=python3`

可直接运行：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
```

## 2. 服务启动

执行：

```powershell
docker compose --env-file .env.production up -d --build
docker compose ps
```

预期：

- `mysql` 为 `healthy`
- `redis` 为 `healthy`
- `backend` 为 `healthy`
- `frontend` 为 `Up`

## 3. 健康检查

执行：

```powershell
curl http://localhost:8080/actuator/health
```

重点确认：

- 顶层 `status` 为 `UP`
- `components.marketData.status` 为 `UP`
- `components.marketData.details.dataSource` 为 `akshare`
- `components.marketData.details.syncStatus.warmup.state` 为 `SUCCESS`

## 4. 主流程烟测

执行：

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

预期全部为 `Passed=True`。

## 5. 关键人工核对

- 首页是否能正常打开
- 搜索 `600519` 是否返回结果
- 详情页是否能切换年份
- 对比 `600519` 和 `000858` 是否返回分析结果
- 登录后收藏和历史是否正常展示
- 个人中心是否能加载用户信息

## 6. 出问题时先看哪里

- 容器状态：`docker compose ps`
- 后端日志：`docker compose logs backend --tail=200`
- 健康检查：`http://localhost:8080/actuator/health`
- 重新触发启动预热：`docker compose restart backend`
