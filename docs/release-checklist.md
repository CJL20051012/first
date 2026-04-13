# 发布清单

## 代码与测试

- 前端 `npm.cmd run test:unit` 通过
- 前端 `npm.cmd run build` 通过
- 后端 `Set-Location backend` 后 `.\mvnw.cmd clean test -q` 通过
- CI 后端 `mvn -B clean test -q` 通过
- GitHub Actions `ci` 工作流通过

## 配置与部署

- `.env.production` 已从模板复制并填写真实值
- `JWT_SECRET`、`MYSQL_PASSWORD`、`MYSQL_ROOT_PASSWORD` 已替换占位值
- `docker compose config -q` 通过
- `deploy/preflight-check.ps1` 通过
- `deploy/build-backend.ps1 -SkipTests` 已生成 `backend/target/*.jar`

## 功能验收

- 首页可正常访问
- 搜索页支持结果、空态、错误态和防抖搜索
- 智能选股页支持多条件筛选、排序和分页
- 智能选股页展示综合因子、分项评分、评分说明和缺失字段提示
- 个股详情页支持趋势图切换、结构化报告生成、因子评分、数据质量提示、保存快照、Markdown/HTML 导出
- 对比页支持切换年度、指标优劣标记和三段式 AI 结论
- 用户研究空间支持观察池分页、历史分页、报告列表、备注与标签
- 报告中心支持按股票代码、名称或摘要关键词检索
- 系统状态页可展示同步任务状态、最近日志、数据覆盖和质量告警
- 外部 AI Provider 未配置或调用失败时，模板 AI fallback 可正常返回

## 冒烟链路

- 匿名搜索 `600519` 成功
- 匿名查看 `600519` 详情成功
- 匿名查看研究报告生成接口成功
- 注册和登录成功
- 登录后加入观察池成功
- 登录后观察池分页接口成功
- 登录后历史分页接口成功
- 登录后系统状态接口成功
- 登录后报告保存与报告列表接口成功
- 登录后报告快照详情接口成功

## 展示材料

- 架构图已更新
- 核心流程图已更新
- 接口清单已更新
- 答辩脚本提纲已更新
- 部署说明已更新

## 最终发布动作

1. 执行 `powershell -ExecutionPolicy Bypass -File .\deploy\build-backend.ps1 -SkipTests`
2. 执行 `docker compose --env-file .env.production up -d --build`
3. 执行 `powershell -ExecutionPolicy Bypass -File .\deploy\smoke-test.ps1`
4. 打开首页、研究空间、报告中心、系统状态页做人工复核
