# 快速运维命令

## 前端

```powershell
npm.cmd run dev
npm.cmd run test:unit
npm.cmd run build
```

## 后端

```powershell
Set-Location backend
.\mvnw.cmd clean test -q
.\mvnw.cmd spring-boot:run -Dspring-boot.run.profiles=mock
```

## Docker

```powershell
docker compose ps
docker compose logs backend --tail=200
docker compose logs frontend --tail=200
powershell -ExecutionPolicy Bypass -File .\deploy\build-backend.ps1 -SkipTests
docker compose --env-file .env.production up -d --build
docker compose down
```

## 预检查与冒烟

```powershell
powershell -ExecutionPolicy Bypass -File .\deploy\preflight-check.ps1
powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1
```

## 系统状态

```powershell
curl http://localhost:8080/actuator/health

$loginBody = @{ username = "your-admin"; password = "your-admin-password" } | ConvertTo-Json
$login = Invoke-RestMethod -Uri "http://localhost:8080/api/user/login" -Method Post -ContentType "application/json" -Body $loginBody
Invoke-RestMethod -Uri "http://localhost:8080/api/admin/system/sync-status" -Headers @{ Authorization = "Bearer $($login.data.token)" }
```

## CI 等价命令

```powershell
npm.cmd run test:unit
npm.cmd run build
Set-Location backend
mvn -B clean test -q
```
