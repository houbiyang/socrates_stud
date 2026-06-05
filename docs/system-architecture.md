# 智学伴 × 苏格拉底系统架构说明

## 1. 总体架构

系统采用 Spring Boot 后端、Vue 3 前端、MySQL 持久化、Redis 会话缓存、SSE 事件推送的 MVP 架构。

```text
前端演示页
  -> REST API
  -> 学习会话服务
  -> Agent 协调器
  -> Provider 抽象层
  -> MySQL / Redis / SSE
```

AI 能力通过 OpenAI-compatible Client 接入 DeepSeek 或 Kimi。AI Provider 失败时回退 RuleBased Provider。

## 2. 后端模块划分

主要模块：

- `session`：学习会话创建、查询、推进。
- `diagnosis`：诊断题、诊断答案提交、结构化诊断结果。
- `learningplan`：基于诊断生成学习规划。
- `discussion`：基于学习规划生成深度讨论。
- `resource`：基于诊断、规划、讨论生成资源包并审核。
- `practice`：生成练习题、提交答案、确定性判题、生成反思。
- `orchestrator`：协调学习会话阶段推进。
- `agent`：多 Agent 消息协议和共享状态。
- `ai`：OpenAI-compatible AI 调用基础层。
- `sse`：SSE 连接和事件推送。

## 3. 前端演示页结构

前端入口：

```text
frontend/src/App.vue
frontend/src/styles.css
```

页面区域：

- 顶部状态区：显示 sessionId、当前阶段、目标知识点、健康检查、完成状态。
- 左侧流程区：展示诊断、规划、讨论、资源练习、反思、完成。
- 中间主内容区：展示诊断题、诊断结果、学习规划、讨论、资源包、练习、判题、反思。
- AI 灰度观测区：展示 AI / RuleBased Provider、供应商、fallback、确定性事实。
- 右侧事件区：展示 SSE 连接状态、阶段事件、AI/fallback 证据。
- 底部操作区：创建会话、推进、刷新、提交诊断答案、提交练习答案。

## 4. MySQL 存储内容

完整链路涉及表：

- `study_session`：会话主表，保存当前阶段、状态、摘要。
- `diagnosis_report`：结构化诊断报告。
- `learning_plan`：学习规划。
- `discussion_turn`：讨论轮次。
- `resource_bundle`：资源包内容快照。
- `exercise_item`：练习题。
- `exercise_record`：学生真实作答记录。
- `reflection_report`：反思报告。

Provider 使用摘要当前不落 MySQL，而是写入 Redis，避免为 MVP 破坏现有表结构。

## 5. Redis 会话状态

Redis key：

```text
study:session:state:{sessionId}
study:session:shared:{sessionId}
```

状态 key 保存：

- 当前阶段：`currentStage`
- 会话状态：`sessionStatus`
- 下一阶段：`nextStage`
- 各阶段 ready 标记：`diagnosisReady`、`learningPlanReady`、`discussionReady`、`resourceReady`、`exerciseReady`、`reflectionReady`
- 练习状态：`practiceStatus`
- 掌握度：`masteryBefore`、`masteryAfter`
- Provider 摘要：`learningPlanProvider`、`discussionProvider` 等
- fallback 摘要：`fallbackStages`、`lastAiErrorSummary`

共享 key 保存阶段结构化内容摘要，供后续阶段读取。

## 6. SSE 事件流

SSE 订阅接口：

```text
GET /api/sessions/{sessionId}/events
```

关键事件：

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

当前前端主要从会话详情读取 Provider/fallback 摘要，同时在 SSE 区展示最近阶段变更和 AI/fallback 证据。

## 7. Provider 抽象

已接入 AI 或可灰度启用的 Provider：

- `LearningPlanProvider`
- `DiscussionProvider`
- `ResourceProvider`
- `ResourceReviewProvider`
- `ExerciseProvider`
- `ReflectionProvider`

保持规则化的 Provider：

- `DiagnosisProvider`

每个 AI Provider 都保留 RuleBased Provider 兜底。Controller 和数据库结构不依赖具体 Provider 类型。

## 8. AI 调用层

AI 调用层位于：

```text
src/main/java/com/zhixueban/socrates/ai
```

核心能力：

- 读取 `.env` 和 `application.yml` 配置。
- 支持 DeepSeek / Kimi。
- 使用 OpenAI-compatible Chat Completions 协议。
- 记录 Provider 使用情况。
- 控制超时、重试、fallback。

配置项：

- `AI_ENABLED`
- `AI_PROVIDER`
- `AI_TEMPERATURE`
- `AI_TIMEOUT`
- `AI_MAX_RETRIES`
- `AI_FALLBACK_ENABLED`
- `DEEPSEEK_BASE_URL`
- `DEEPSEEK_API_KEY`
- `DEEPSEEK_MODEL`
- `KIMI_BASE_URL`
- `KIMI_API_KEY`
- `KIMI_MODEL`

模块级开关：

- `AI_LEARNING_PLAN_ENABLED`
- `AI_DISCUSSION_ENABLED`
- `AI_RESOURCE_ENABLED`
- `AI_RESOURCE_REVIEW_ENABLED`
- `AI_EXERCISE_ENABLED`
- `AI_REFLECTION_ENABLED`

## 9. fallback 机制

触发 fallback 的典型情况：

- `AI_ENABLED=false`
- 模块级开关关闭
- `.env` 不存在
- API Key 缺失
- 主供应商失败
- 备用供应商失败
- 模型超时
- 返回空内容
- 返回非 JSON
- JSON 缺关键字段
- 结构化校验失败

fallback 后结果由 RuleBased Provider 生成，主链路继续运行。

## 10. 确定性判题与掌握度计算

系统明确保持：

```text
DiagnosisProvider=RULE_BASED
判题=DETERMINISTIC
掌握度计算=DETERMINISTIC
```

判题逻辑：

- 读取 `exercise_item.correctAnswer`。
- 读取学生提交的 `submittedAnswer`。
- 确定性比较答案是否一致。
- 写入 `exercise_record`。

掌握度事实：

- 基于 `exercise_record`、正确率和误区命中情况更新。
- AI 反思只能增强表达。
- AI 不能改写判题结果、练习记录或确定性掌握度事实。

## 11. 稳定性边界

为了保证演示稳定：

- 前端只在资源包存在或会话到达 `PRACTICING/COMPLETED` 后查询练习题。
- 没有提交练习答案时，不生成最终反思报告。
- AI 失败时自动回退规则 Provider。
- 诊断入口不接入 AI。
