# 最终交付清单

## 1. 交付物清单

| 类型 | 路径 | 状态 |
| --- | --- | --- |
| 后端源码 | `src/main/java` | 已具备 |
| 后端配置 | `src/main/resources/application.yml` | 已具备 |
| 数据库初始化 SQL | `src/main/resources/db/mysql/V1__init_mvp_schema.sql` | 已具备 |
| 前端源码 | `frontend/src` | 已具备 |
| 前端构建配置 | `frontend/package.json`、`frontend/vite.config.ts` | 已具备 |
| AI 配置示例 | `.env.example` | 已具备，Key 为空 |
| 忽略规则 | `.gitignore` | 已具备，包含 `.env`、日志、构建产物 |
| README | `README.md` | 已具备 |
| `.env` 启动脚本 | `scripts/start-with-env.ps1` | 已具备，不打印密钥值 |
| 演示脚本 | `scripts/demo-mvp-flow.ps1` | 已具备 |
| 回归脚本 | `scripts/regression-mvp-flow.ps1` | 已具备 |
| AI 全链路验证脚本 | `scripts/verify-ai-full-flow.ps1` | 已具备 |
| AI 资源验证脚本 | `scripts/verify-ai-resource-flow.ps1` | 已具备 |
| Docker 镜像构建文件 | `Dockerfile` | 已具备 |
| Docker 编排文件 | `docker-compose.yml` | 已具备 |
| 演示文档 | `docs/demo-script.md` | 已具备 |
| 答辩文档 | `docs/defense-guide.md` | 已具备 |
| 架构文档 | `docs/system-architecture.md` | 已具备 |
| Agent 协议文档 | `docs/agent-protocol.md` | 已具备 |
| AI 灰度与 fallback 文档 | `docs/ai-gray-and-fallback.md` | 已具备 |
| MVP 验收清单 | `docs/mvp-acceptance-checklist.md` | 已具备 |
| 回归测试清单 | `docs/regression-test-checklist.md` | 已具备 |
| 最终提交说明 | `docs/final-submission-guide.md` | 已具备 |
| 最终答辩讲稿 | `docs/final-defense-script.md` | 已具备 |
| 最终答辩问答清单 | `docs/final-qa-checklist.md` | 已具备 |
| 版本冻结说明 | `docs/version-freeze-notes.md` | 已具备 |

## 2. 配置安全检查

必须满足：

- `.env` 不提交。
- `.gitignore` 包含 `.env`。
- `.env.example` 不包含真实 Key。
- `application.yml` 不包含真实 API Key。
- `docs` 不包含真实 API Key。
- `scripts` 不包含真实 API Key。
- 日志示例不包含真实 API Key。

当前允许出现的 Key 字段只应为空值：

```env
DEEPSEEK_API_KEY=
KIMI_API_KEY=
```

## 3. 构建检查

后端：

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
```

前端：

```powershell
Set-Location frontend
npm install
npm run build
```

本轮最终检查结果：

- 后端 `.\mvnw.cmd clean package` 已通过。
- 后端测试结果：`Tests run: 46, Failures: 0, Errors: 0, Skipped: 0`。
- 前端 `npm install` 已完成。
- 前端 `npm run build` 已通过。
- 当前本机 Redis `6379` 未监听，完整 MVP 链路脚本需要先启动 Redis 后执行。

## 4. 完整 MVP 链路检查

前置条件：

- MySQL 已启动。
- Redis 已启动。
- 后端已启动。
- 前端已启动。

脚本：

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase22-sse-events.log"
```

成功标准：

- 健康检查 `UP`。
- 创建会话成功。
- 提交诊断答案成功。
- 生成学习规划。
- 生成深度讨论。
- 生成资源包并审核。
- 生成练习题。
- 提交练习答案。
- 写入 `exercise_record`。
- 生成反思报告。
- 会话进入 `COMPLETED`。
- SSE 捕获关键阶段事件。
- Redis 状态包含完成态。
- MySQL 八张主链路表均有同一 `sessionId` 数据。

## 5. AI 灰度检查

规则链路：

```env
AI_ENABLED=false
```

预期：

- 完整链路可跑通。
- Provider 显示 `RULE_BASED`。
- 前端显示 `DiagnosisProvider=RULE_BASED`。
- 前端显示 `判题=DETERMINISTIC`。
- 前端显示 `掌握度计算=DETERMINISTIC`。

AI 尝试且可 fallback：

```env
AI_ENABLED=true
AI_LEARNING_PLAN_ENABLED=true
AI_DISCUSSION_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_EXERCISE_ENABLED=true
AI_REFLECTION_ENABLED=true
AI_FALLBACK_ENABLED=true
```

验证脚本：

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

预期：

- AI 成功时记录 `AI:deepseek/...` 或 `AI:kimi/...`。
- AI 失败时记录 fallback 阶段和原因。
- 完整学习链路不失败。

## 6. 答辩关键口径

必须明确：

- 这不是普通 AI 问答，而是结构化学习闭环。
- 诊断、规划、讨论、资源、练习、反思逐阶段依赖。
- AI Provider 是增强层，不是主流程本身。
- RuleBased Provider 是稳定兜底。
- `DiagnosisProvider` 保持规则化。
- 判题和掌握度保持确定性。
- `exercise_record` 必须来自真实提交答案。
- 没有练习提交不能生成最终反思报告。

## 7. 当前风险

- 真实模型可能返回非 JSON，系统会 fallback，但 AI 成功率依赖模型输出稳定性。
- 本地演示依赖 MySQL 和 Redis 正常启动。
- `.env` 修改后必须重启后端。
- 当前 Provider 审计主要写 Redis，不落 MySQL。
- SSE 单条事件尚未完全标准化携带 Provider 审计字段。

## 8. 提交前人工确认

- 确认 `.env` 不在提交列表。
- 确认没有真实 API Key。
- 确认 MySQL、Redis 能启动。
- 确认后端健康检查通过。
- 确认前端可访问。
- 确认至少跑通一次 `scripts/demo-mvp-flow.ps1`。
- 确认答辩时使用的 `.env` 与演示策略一致。
