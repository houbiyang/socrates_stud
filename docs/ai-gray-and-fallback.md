# AI 灰度与 fallback 说明

## 1. 设计目标

AI 能力用于增强规划、讨论、资源、练习和反思表达，但不能影响 MVP 主链路稳定性。

默认策略：

- `AI_ENABLED=false` 时完整规则链路必须可运行。
- 模块级 AI 开关关闭时，对应模块使用 RuleBased Provider。
- AI 调用失败时自动 fallback 到 RuleBased Provider。
- `DiagnosisProvider` 始终保持 `RULE_BASED`。
- 判题和掌握度计算始终保持 `DETERMINISTIC`。

## 2. 全局配置

`.env` 位于项目根目录：

```text
C:\Users\80644\Desktop\codex-study\study\.env
```

全局开关：

```env
AI_ENABLED=false
AI_PROVIDER=deepseek
AI_TEMPERATURE=0.2
AI_TIMEOUT=10
AI_MAX_RETRIES=1
AI_FALLBACK_ENABLED=true
```

说明：

- `AI_ENABLED`：总开关。
- `AI_PROVIDER`：主供应商，支持 `deepseek` 或 `kimi`。
- `AI_TEMPERATURE`：采样温度，演示建议保持低温。
- `AI_TIMEOUT`：调用超时时间，单位秒。
- `AI_MAX_RETRIES`：供应商内部最大重试次数。
- `AI_FALLBACK_ENABLED`：主供应商失败后是否尝试备用供应商。

## 3. 模块级开关

```env
AI_LEARNING_PLAN_ENABLED=false
AI_DISCUSSION_ENABLED=false
AI_RESOURCE_ENABLED=false
AI_RESOURCE_REVIEW_ENABLED=false
AI_EXERCISE_ENABLED=false
AI_REFLECTION_ENABLED=false
```

模块含义：

- `AI_LEARNING_PLAN_ENABLED`：学习规划。
- `AI_DISCUSSION_ENABLED`：深度讨论。
- `AI_RESOURCE_ENABLED`：资源生成。
- `AI_RESOURCE_REVIEW_ENABLED`：资源审核。
- `AI_EXERCISE_ENABLED`：练习生成。
- `AI_REFLECTION_ENABLED`：反思表达。

没有 `AI_DIAGNOSIS_ENABLED`。诊断保持规则化。

## 4. DeepSeek / Kimi 切换

DeepSeek：

```env
AI_PROVIDER=deepseek
DEEPSEEK_BASE_URL=https://api.deepseek.com/v1
DEEPSEEK_API_KEY=
DEEPSEEK_MODEL=deepseek-v4-pro
```

Kimi：

```env
AI_PROVIDER=kimi
KIMI_BASE_URL=https://api.moonshot.cn/v1
KIMI_API_KEY=
KIMI_MODEL=kimi-2.5
```

切换后必须重启后端。
真实 Key 只允许写入本机 `.env`，不要写入文档或仓库。

## 5. 推荐灰度顺序

不要一开始全开。建议顺序：

1. `AI_ENABLED=false`：验证规则链路。
2. `AI_ENABLED=true`，但不填 Key：验证 fallback 链路。
3. 只开 `AI_LEARNING_PLAN_ENABLED=true`。
4. 只开 `AI_DISCUSSION_ENABLED=true`。
5. 只开 `AI_RESOURCE_ENABLED=true` 和 `AI_RESOURCE_REVIEW_ENABLED=true`。
6. 只开 `AI_EXERCISE_ENABLED=true`。
7. 只开 `AI_REFLECTION_ENABLED=true`。
8. 除诊断外全开。

每组配置后运行：

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

## 6. fallback 触发条件

以下情况都会回退：

- `AI_ENABLED=false`。
- 模块级开关关闭。
- `.env` 不存在。
- API Key 缺失。
- 主供应商调用失败。
- `AI_FALLBACK_ENABLED=true` 时备用供应商仍失败。
- 模型超时。
- 模型返回空内容。
- 模型返回非 JSON。
- 模型返回 Markdown 包裹 JSON。
- JSON 缺少关键字段。
- JSON 字段类型不符合当前 DTO。
- AI 练习题 `options` 与 `correctAnswer` 不匹配。
- AI 反思事实字段与确定性结果冲突。

fallback 后业务结果由 RuleBased Provider 生成。

## 7. JSON 结构化约束

AI Provider 不允许把纯文本直接塞入业务表。

必须结构化映射：

- 学习规划 -> `StructuredLearningPlanResponse`
- 深度讨论 -> `StructuredDiscussionResultResponse`
- 资源包 -> `StructuredResourceBundleResponse`
- 资源审核 -> `ResourceReviewResultResponse`
- 练习题 -> `StructuredExerciseItemResponse`
- 反思报告 -> `StructuredReflectionReportResponse`

解析失败或字段校验失败都会 fallback。

## 8. 前端如何确认 Provider 状态

前端 AI 灰度观测区展示：

- 全局 AI 状态：`AI_ENABLED`
- 当前供应商：`deepseek` / `kimi` / `none`
- 学习规划 Provider。
- 深度讨论 Provider。
- 资源生成 Provider。
- 资源审核 Provider。
- 练习生成 Provider。
- 反思生成 Provider。
- 诊断 Provider：固定 `RULE_BASED`
- 判题：固定 `DETERMINISTIC`
- 掌握度计算：固定 `DETERMINISTIC`
- fallback 阶段列表。
- 最近 fallback 原因。

示例：

```text
学习规划 AI:deepseek/deepseek-v4-pro
深度讨论 RULE_BASED fallback
最近 fallback 原因：AI Provider 未配置可用 API Key
```

## 9. Redis 如何确认 Provider 状态

```powershell
redis-cli HGETALL study:session:state:{sessionId}
```

关键字段：

```text
diagnosisProvider=RULE_BASED
learningPlanProvider=AI:deepseek/deepseek-v4-pro 或 RULE_BASED
discussionProvider=AI:deepseek/deepseek-v4-pro 或 RULE_BASED
resourceProvider=AI:deepseek/deepseek-v4-pro 或 RULE_BASED
resourceReviewProvider=AI:deepseek/deepseek-v4-pro 或 RULE_BASED
exerciseProvider=AI:deepseek/deepseek-v4-pro 或 RULE_BASED
reflectionProvider=AI:deepseek/deepseek-v4-pro 或 RULE_BASED
fallbackStages=...
lastAiErrorSummary=...
```

## 10. 日志如何确认 Provider 状态

AI 成功关键字：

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

fallback 关键字：

```text
AI Provider 缺少 API Key
AI Provider 调用失败
自动回退规则化
不是纯 JSON
JSON 解析失败
缺少
字段校验
```

日志允许展示 provider、model、响应长度、耗时和错误摘要，禁止打印真实 API Key。

## 11. 为什么 DiagnosisProvider 不接入 AI

诊断是学习评估入口，必须稳定可复现。

保持 `DiagnosisProvider=RULE_BASED` 的原因：

- 保证掌握度和误区标签稳定。
- 保证同一组诊断答案能复现同一规划路径。
- 避免模型随机性污染后续链路。
- 答辩时可以清楚说明评估事实不是模型臆测。

## 12. 为什么判题和掌握度确定性

系统明确展示：

```text
判题=DETERMINISTIC
掌握度计算=DETERMINISTIC
```

原因：

- `exercise_record` 必须基于真实学生答案。
- 判题由 `submittedAnswer` 和 `correctAnswer` 确定性比较。
- 掌握度基于正确率和误区命中情况。
- AI 反思不能覆盖确定性掌握度事实。

这保证学习评估结果稳定可信。
