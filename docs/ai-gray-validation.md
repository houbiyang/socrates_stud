# AI 全链路灰度验证说明

## 目标

验证除 `DiagnosisProvider` 外的 AI 增强链路是否稳定：

规则化诊断 -> AI 学习规划 -> AI 深度讨论 -> AI 资源生成 -> AI 资源审核 -> AI 练习生成 -> 确定性判题 -> AI 反思 -> 会话完成。

本阶段不接入 `DiagnosisProvider`，不让 AI 判题，不让 AI 改写 `exercise_record`，不让 AI 覆盖确定性掌握度事实。

## 默认配置

项目根目录 `.env` 默认保持保守：

```env
AI_ENABLED=false
AI_LEARNING_PLAN_ENABLED=false
AI_DISCUSSION_ENABLED=false
AI_RESOURCE_ENABLED=false
AI_RESOURCE_REVIEW_ENABLED=false
AI_EXERCISE_ENABLED=false
AI_REFLECTION_ENABLED=false
AI_PROVIDER=deepseek
AI_FALLBACK_ENABLED=true
```

没有 API Key 时，完整 MVP 链路必须成功，所有 AI 阶段应自动回退规则 Provider。

## 模块级开关

- `AI_ENABLED=false`：全局关闭 AI，所有已接入 AI 的模块走规则 Provider。
- `AI_LEARNING_PLAN_ENABLED=true`：仅允许学习规划尝试 AI。
- `AI_DISCUSSION_ENABLED=true`：仅允许深度讨论尝试 AI。
- `AI_RESOURCE_ENABLED=true`：允许资源生成尝试 AI。
- `AI_RESOURCE_REVIEW_ENABLED=true`：允许资源审核尝试 AI。
- `AI_EXERCISE_ENABLED=true`：允许练习题生成尝试 AI。
- `AI_REFLECTION_ENABLED=true`：允许反思报告表达增强尝试 AI。
- `AI_FALLBACK_ENABLED=true`：主供应商失败后允许尝试备用供应商。

## 供应商切换

DeepSeek：

```env
AI_PROVIDER=deepseek
DEEPSEEK_BASE_URL=https://api.deepseek.com/v1
DEEPSEEK_MODEL=deepseek-v4-pro
```

Kimi：

```env
AI_PROVIDER=kimi
KIMI_BASE_URL=https://api.moonshot.cn/v1
KIMI_MODEL=kimi-2.5
```

不要把真实 `DEEPSEEK_API_KEY` 或 `KIMI_API_KEY` 写入仓库。

## 八组灰度配置

1. 全 AI 关闭：`AI_ENABLED=false`。预期完整规则链路成功。
2. AI 开启但无 Key：`AI_ENABLED=true` 且模块开关开启，但 API Key 留空。预期全部回退规则 Provider。
3. 只开 AI 规划：只设置 `AI_LEARNING_PLAN_ENABLED=true`。
4. 只开 AI 讨论：只设置 `AI_DISCUSSION_ENABLED=true`。
5. 只开 AI 资源与审核：只设置 `AI_RESOURCE_ENABLED=true`、`AI_RESOURCE_REVIEW_ENABLED=true`。
6. 只开 AI 练习：只设置 `AI_EXERCISE_ENABLED=true`，判题仍确定性。
7. 只开 AI 反思：只设置 `AI_REFLECTION_ENABLED=true`，掌握度事实仍确定性。
8. 全 AI 开启：除诊断外所有模块开关开启，任一 AI 阶段失败都必须回退并完成会话。

每组配置调整后需要重启后端。

## 验证脚本

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

脚本会执行：

- 健康检查。
- 创建会话。
- 规则化诊断并提交诊断答案。
- 推进规划、讨论、资源、审核、练习生成。
- 提交练习答案。
- 验证确定性判题。
- 查询反思报告。
- 验证会话完成。
- 验证 Redis Provider 摘要。
- 验证 SSE 关键事件。
- 可选验证 MySQL 八张主链路表。

## Redis Provider 摘要

完整链路后，`study:session:state:{sessionId}` 应包含：

- `diagnosisProvider=RULE_BASED`
- `learningPlanProvider=AI:deepseek/deepseek-v4-pro` 或 `RULE_BASED`
- `discussionProvider=AI:deepseek/deepseek-v4-pro` 或 `RULE_BASED`
- `resourceProvider=AI:deepseek/deepseek-v4-pro` 或 `RULE_BASED`
- `resourceReviewProvider=AI:deepseek/deepseek-v4-pro` 或 `RULE_BASED`
- `exerciseProvider=AI:deepseek/deepseek-v4-pro` 或 `RULE_BASED`
- `reflectionProvider=AI:deepseek/deepseek-v4-pro` 或 `RULE_BASED`
- `fallbackStages=...`
- `lastAiErrorSummary=...`

Provider 摘要只写 Redis，不落 MySQL，原因是当前数据库表没有稳定的 Provider 审计字段；为避免破坏已跑通主链路，本阶段不改表结构。

## 日志关键字

确认 AI 调用：

```text
AI Provider 调用开始
AI Provider 响应已接收
AI Provider 调用成功
AI 学习规划生成成功
AI 深度讨论生成成功
AI 资源生成成功
AI 资源审核成功
AI 练习生成成功
AI 反思生成成功
```

确认 fallback：

```text
AI Provider 缺少 API Key
AI Provider 调用失败
自动回退规则化
不是纯 JSON
JSON 解析失败
缺少
字段校验通过
```

日志允许打印 provider、model、响应长度、耗时、错误摘要；禁止打印 API Key 和完整超长模型响应。

## JSON 稳定性

以下 AI 输出必须结构化解析，失败必须回退：

- `learning_plan`
- `discussion_turn`
- `resource_bundle`
- `resource_review_result`
- `exercise_item`
- `reflection_report`

非 JSON、Markdown 包裹 JSON、空内容、缺字段、字段类型错误都会触发规则 Provider 回退。

## 判题与事实稳定性

- `correctAnswer` 来自 `exercise_item`。
- `submittedAnswer` 与 `correctAnswer` 由 `PracticeFlowServiceImpl` 确定性比较。
- `exercise_record` 由确定性判题写入。
- `masteryBefore`、`masteryAfter`、`exerciseAccuracy` 由规则 Provider 先计算。
- `AiReflectionProvider` 只能增强表达，最终事实字段会被确定性结果覆盖。

## MySQL 验收

同一个 `sessionId` 至少应有：

- `study_session`
- `diagnosis_report`
- `learning_plan`
- `discussion_turn`
- `resource_bundle`
- `exercise_item`
- `exercise_record`
- `reflection_report`

关键状态应为完成或已生成，内容快照应能反序列化。

## Redis 验收

`study:session:state:{sessionId}` 至少应包含：

- `currentStage=COMPLETED`
- `diagnosisReady=true`
- `learningPlanReady=true`
- `discussionReady=true`
- `resourceReady=true`
- `exerciseReady=true`
- `exerciseSubmitted=true`
- `reflectionReady=true`
- Provider 摘要字段

## SSE 验收

SSE 日志至少应包含：

- `connected`
- `session-state-snapshot`
- `diagnosis-result-generated`
- `learning-plan-generated`
- `discussion-turn-generated`
- `resource-generated`
- `resource-reviewed`
- `exercise-generated`
- `exercise-answer-submitted`
- `reflection-completed`
- `session-completed`

## 前端验收

打开前端演示页后确认：

- 当前 `sessionId` 和阶段展示正常。
- 诊断结果仍来自规则化诊断。
- 规划、讨论、资源、练习、反思结果可展示。
- SSE 事件区能看到完整链路事件。
- 提交练习答案后，练习记录和反思报告正常展示。

## 常见失败原因

- `.env` 改动后没有重启后端。
- 模块级开关未开启。
- API Key 为空或供应商模型名错误。
- MySQL、Redis 未启动。
- AI 返回非 JSON 或缺字段，触发规则回退。
- `AI_FALLBACK_ENABLED=false` 时主供应商失败不会尝试备用供应商，但业务 Provider 仍应回退规则链路。

## DiagnosisProvider 确认方式

Redis 中应始终看到：

```text
diagnosisProvider=RULE_BASED
```

代码中没有 `AiDiagnosisProvider`，诊断仍由规则化 `DiagnosisProvider` 处理。
