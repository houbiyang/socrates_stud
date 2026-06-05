# MVP 最小验收清单

## 1. 启动验收

| 项目 | 检查方式 | 预期 |
| --- | --- | --- |
| MySQL | `mysql -uroot -p -e "select 1"` | 返回 `1` |
| Redis | `redis-cli PING` | `PONG` |
| 后端 | `GET http://127.0.0.1:8080/api/health` | `status=UP` |
| 前端 | 访问 `http://127.0.0.1:5173/` | 第一屏为学习会话演示控制台 |

## 2. 前端展示验收

- 显示当前 `sessionId`。
- 显示当前阶段。
- 显示目标知识点。
- 显示健康检查状态。
- 显示学习闭环流程。
- 显示诊断题和诊断结果。
- 显示学习规划。
- 显示深度讨论轮次。
- 显示资源包。
- 显示练习题。
- 显示判题记录。
- 显示反思报告。
- 显示 SSE 事件流。
- 显示 AI 灰度观测区。
- 明确显示 `DiagnosisProvider=RULE_BASED`。
- 明确显示 `判题=DETERMINISTIC`。
- 明确显示 `掌握度计算=DETERMINISTIC`。

## 3. 接口链路验收

按顺序执行：

1. `GET /api/health`
2. `POST /api/sessions`
3. `GET /api/sessions/{sessionId}/events`
4. `GET /api/sessions/{sessionId}/diagnosis/questions`
5. `POST /api/sessions/{sessionId}/advance`
6. `POST /api/sessions/{sessionId}/diagnosis/answers`
7. 多次 `POST /api/sessions/{sessionId}/advance`，直到 `PRACTICING`
8. `GET /api/sessions/{sessionId}/resources`
9. `GET /api/sessions/{sessionId}/practice/exercises`
10. `POST /api/sessions/{sessionId}/practice/answers`
11. `GET /api/sessions/{sessionId}/practice/records`
12. `GET /api/sessions/{sessionId}/practice/reflection`
13. `GET /api/sessions/{sessionId}`

也可以直接运行：

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase21-sse-events.log"
```

AI 灰度验收：

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

## 4. 业务阶段验收

| 阶段 | 验收点 | 预期 |
| --- | --- | --- |
| 创建会话 | `study_session` | 新增会话，阶段 `CREATED` |
| 诊断 | `diagnosis_report` | 生成掌握度、误区标签、前序缺口 |
| 规划 | `learning_plan` | 基于诊断生成学习目标、讨论焦点、资源需求、练习计划 |
| 深度讨论 | `discussion_turn` | 基于 `discussionFocus` 生成结构化讨论 |
| 资源生成 | `resource_bundle` | 基于诊断、规划、讨论生成资源包 |
| 资源审核 | `resource_bundle.reviewStatus` | 审核通过或最多 2 次返工 |
| 练习生成 | `exercise_item` | 基于资源包和误区生成练习 |
| 练习提交 | `exercise_record` | 写入真实作答记录 |
| 判题 | `exercise_record.answer_result` | 由确定性规则判断 |
| 掌握度更新 | Redis / 反思报告 | 基于作答正确率和误区命中 |
| 反思报告 | `reflection_report` | 基于真实 `exercise_record` 生成 |
| 会话完成 | `study_session` | `current_stage=COMPLETED` |

## 5. MySQL 验收

同一个 `sessionId` 必须能看到：

- `study_session`：1 条。
- `diagnosis_report`：至少 1 条。
- `learning_plan`：至少 1 条。
- `discussion_turn`：至少 1 条。
- `resource_bundle`：至少 1 条。
- `exercise_item`：至少 1 条。
- `exercise_record`：至少 1 条。
- `reflection_report`：至少 1 条。

关键状态：

- `study_session.current_stage=COMPLETED`
- `study_session.session_status=COMPLETED`
- `diagnosis_report.diagnosis_status=COMPLETED`
- `learning_plan.plan_status=GENERATED`
- `resource_bundle.resource_status=GENERATED`
- `exercise_item.item_status=PUBLISHED`
- `exercise_record.record_status=COMPLETED`
- `reflection_report.reflection_status=COMPLETED`

## 6. Redis 验收

```powershell
redis-cli HGETALL study:session:state:{sessionId}
redis-cli HGETALL study:session:shared:{sessionId}
```

必须包含：

- `currentStage=COMPLETED`
- `sessionStatus=COMPLETED`
- `diagnosisReady=true`
- `learningPlanReady=true`
- `discussionReady=true`
- `resourceReady=true`
- `exerciseReady=true`
- `exerciseSubmitted=true`
- `reflectionReady=true`
- `practiceStatus=REFLECTION_COMPLETED`
- `masteryBefore`
- `masteryAfter`
- `exerciseAccuracy`
- `diagnosisProvider=RULE_BASED`

AI 灰度字段：

- `learningPlanProvider`
- `discussionProvider`
- `resourceProvider`
- `resourceReviewProvider`
- `exerciseProvider`
- `reflectionProvider`
- `fallbackStages`
- `lastAiErrorSummary`

## 7. SSE 验收

必须能看到：

- `connected`
- `session-state-snapshot`
- `session-stage-changed`
- `diagnosis-questions-ready`
- `diagnosis-result-generated`
- `learning-plan-generated`
- `discussion-turn-generated`
- `resource-generated`
- `resource-reviewed`
- `exercise-generated`
- `exercise-answer-submitted`
- `mastery-updated`
- `reflection-completed`
- `session-completed`

## 8. AI 灰度验收

### AI 全关闭

`.env`：

```env
AI_ENABLED=false
```

预期：

- 完整链路通过。
- Provider 显示 `RULE_BASED` 或未执行。
- 无 AI 调用成功日志。
- 前端明确显示确定性事实。

### AI 开启但无 Key

`.env`：

```env
AI_ENABLED=true
AI_LEARNING_PLAN_ENABLED=true
AI_DISCUSSION_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_EXERCISE_ENABLED=true
AI_REFLECTION_ENABLED=true
DEEPSEEK_API_KEY=
KIMI_API_KEY=
```

预期：

- 完整链路通过。
- 前端显示 fallback 阶段。
- Redis 记录 `fallbackStages`。
- 日志出现 `AI Provider 未配置可用 API Key` 或类似错误摘要。

### 单模块 AI 开启

逐个开启：

- `AI_LEARNING_PLAN_ENABLED=true`
- `AI_DISCUSSION_ENABLED=true`
- `AI_RESOURCE_ENABLED=true`
- `AI_RESOURCE_REVIEW_ENABLED=true`
- `AI_EXERCISE_ENABLED=true`
- `AI_REFLECTION_ENABLED=true`

预期：

- 对应模块尝试 AI。
- 成功时显示 `AI:deepseek/...` 或 `AI:kimi/...`。
- 失败时 fallback 到 `RULE_BASED`。
- 主链路不中断。

## 9. 规则化兜底链路验收

即使没有任何 API Key，也必须满足：

- 可以创建会话。
- 可以提交诊断。
- 可以生成规划。
- 可以生成讨论。
- 可以生成资源和审核。
- 可以生成练习。
- 可以提交答案并写入 `exercise_record`。
- 可以生成反思报告。
- 可以完成会话。

## 10. 稳定性检查

- 未提交诊断答案时，不能跳过到已诊断阶段。
- 未生成资源包时，前端不应提前请求练习题。
- 未提交练习答案时，不能生成最终反思报告。
- 练习提交后才允许写入 `exercise_record`。
- AI 返回异常时不应导致会话失败。
- 真实 API Key 不应出现在日志、文档或仓库中。

## 11. 最小通过标准

本项目可提交的最低标准：

- `.\mvnw.cmd test` 通过。
- `.\mvnw.cmd package -DskipTests` 通过。
- `cd frontend; npm run build` 通过。
- `.\scripts\demo-mvp-flow.ps1` 跑通。
- 前端完整演示一轮会话。
- AI 灰度观测区显示 Provider、fallback 和确定性事实。
- 文档能解释为什么诊断、判题和掌握度保持确定性。
