# 第十二阶段回归测试清单

## 测试目标

保证 MVP 核心链路不会被后续修改破坏：

诊断 -> 规划 -> 深度讨论 -> 资源生成 -> 练习提交 -> 判题 -> 掌握度更新 -> 反思报告 -> 会话完成。

## 后端单元测试

运行命令：

```powershell
.\mvnw.cmd test
```

覆盖点：

- `LearningFlowRuleProviderTest`：诊断规则、学习规划规则、深度讨论规则、资源生成与审核规则。
- `PracticeReflectionProviderTest`：练习题生成、反思报告生成、无练习记录禁止生成最终反思、掌握度更新。

这些测试不依赖 MySQL、Redis 或外部模型，适合每次提交前快速运行。

## 完整链路回归脚本

前置条件：

- Java 21 已配置。
- 后端已启动在 `http://127.0.0.1:8080/api`。
- MySQL 8 与 Redis 7 已启动。
- 已执行 `src/main/resources/db/mysql/V1__init_mvp_schema.sql`。

运行命令：

```powershell
.\scripts\regression-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api"
```

如果只想验证接口、Redis、SSE，不检查 MySQL：

```powershell
.\scripts\regression-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SkipDatabaseCheck
```

如果只想验证后端链路，不跑前端构建：

```powershell
.\scripts\regression-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SkipFrontendBuild
```

脚本校验内容：

- 健康检查为 `UP`。
- 创建学习会话并获取 `sessionId`。
- 获取诊断题并提交固定答案。
- 诊断结果包含 `FORCE_ACCELERATION_DIRECTION_CONFUSION`，且 `needDiscussion=true`。
- 推进到 `PRACTICING` 并生成练习题。
- 提交练习答案并生成 `exercise_record`。
- 生成反思报告，且 `masteryAfter >= masteryBefore`。
- 会话详情进入 `COMPLETED`。
- Redis 状态包含 `COMPLETED`、`reflectionReady`、`exerciseRecordCount`。
- SSE 文件包含关键事件：`connected`、`diagnosis-result-generated`、`resource-generated`、`exercise-answer-submitted`、`reflection-completed`、`session-completed`。
- MySQL 八张核心表均有同一个 `sessionId` 的有效数据。

## 前端构建检查

运行命令：

```powershell
cd frontend
npm run build
```

覆盖点：

- Vue 3 + Vite + TypeScript 能通过类型检查和生产构建。
- 演示页入口 `frontend/src/App.vue` 能正常编译。
- 关键接口调用、SSE 展示和页面状态绑定不会出现 TypeScript 编译错误。

## 当前未覆盖风险

- 未引入浏览器 E2E 测试工具，页面点击流程仍以人工或浏览器验证为主。
- 完整链路脚本依赖本地 MySQL、Redis 和后端服务可用。
- SSE 校验验证事件到达，不验证事件顺序的每一个细节。
- MySQL 校验验证关键表存在有效数据，不做全字段内容深度断言。
