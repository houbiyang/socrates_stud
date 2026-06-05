# 多 Agent 协作协议说明

## 1. Agent 列表

当前 MVP 采用多 Agent 协调思想，但不要求每个 Agent 都是真实大模型。Agent 可以由 RuleBased Provider 或 AI Provider 生成结构化输出。

| Agent | 职责 | 当前输入 | 当前输出 |
| --- | --- | --- | --- |
| 诊断师 Agent | 识别掌握度、前序缺口、误区标签 | 诊断答案 | `diagnosis_report` |
| 规划师 Agent | 生成学习目标、补弱建议、讨论焦点、资源需求、练习计划 | `diagnosis_report` | `learning_plan` |
| 引导师 Agent | 提出讨论焦点和讨论任务 | `learning_plan.discussionFocus` | `discussion_turn` |
| 正方 Agent | 给出主解释路径 | 讨论焦点、诊断误区 | `discussion_turn` |
| 反方 Agent | 提出误区质疑、反例、边界条件 | 误区标签、讨论焦点 | `discussion_turn` |
| 综合 Agent | 输出综合结论 | 讨论轮次 | `discussion_turn.synthesisConclusion` |
| 内容生成师 Agent | 生成资源包 | 诊断、规划、讨论综合结论 | `resource_bundle` |
| 审核师 Agent | 审核资源包 | 资源包、诊断误区、讨论结论 | 审核状态和问题 |
| 教练 Agent | 基于练习记录生成反思 | `exercise_item`、`exercise_record` | `reflection_report` |

## 2. 统一消息结构

Agent 阶段输出通过统一消息结构承载：

```text
AgentMessageEnvelope
  messageId
  sessionId
  agentType
  messageType
  stageCode
  payload
  createdTime
```

`payload` 包含：

```text
title
summary
structuredContent
studentInterventionPlaceholder
```

设计目的：

- 不让 Agent 输出变成不可解析的自由文本。
- 支持 MySQL 内容快照。
- 支持 Redis 共享状态。
- 支持 SSE 阶段事件。
- 支持后续替换为真实 AI Provider。

## 3. 会话共享状态

共享状态对象用于在阶段间传递关键结果：

```text
LearningSessionSharedState
  sessionId
  studentId
  targetKnowledgePointId
  currentStage
  cacheVersion
  diagnosis
  learningPlan
  discussionRounds
  resourceBundle
  exerciseItems
  exerciseRecords
  reflectionReport
  currentProgress
```

共享状态保证后续阶段不是重新生成固定数据，而是使用前序阶段结果。

## 4. 协调器推进阶段

协调器入口：

```text
AgentOrchestrator.advance(runtimeContext)
```

阶段流转：

```text
CREATED
  -> DIAGNOSING
  -> DIAGNOSED
  -> PLANNING
  -> PLANNED
  -> DISCUSSING
  -> DISCUSSED
  -> PRACTICING
  -> COMPLETED
```

关键门禁：

- `DIAGNOSING -> DIAGNOSED`：必须已有诊断结果。
- `PLANNING -> PLANNED`：必须已有诊断结果。
- `DISCUSSING -> DISCUSSED`：必须已有学习规划和诊断结果。
- `DISCUSSED -> PRACTICING`：必须已有诊断、规划、讨论记录。
- `PRACTICING -> COMPLETED`：不能靠推进直接完成，必须提交练习答案。

## 5. 每阶段 MySQL / Redis / SSE 写入

| 阶段 | MySQL | Redis | SSE |
| --- | --- | --- | --- |
| 诊断 | `diagnosis_report` | `diagnosisReady`、掌握度、误区标签、`diagnosisProvider=RULE_BASED` | `diagnosis-result-generated` |
| 规划 | `learning_plan` | `learningPlanReady`、讨论焦点、Provider 摘要 | `learning-plan-generated` |
| 讨论 | `discussion_turn` | `discussionReady`、讨论焦点、Provider 摘要 | `discussion-turn-generated` |
| 资源 | `resource_bundle` | `resourceReady`、审核状态、Provider 摘要 | `resource-generated`、`resource-reviewed` |
| 练习 | `exercise_item` | `exerciseReady`、Provider 摘要 | `exercise-generated` |
| 判题 | `exercise_record` | `exerciseSubmitted`、正确率、误区命中 | `exercise-answer-submitted` |
| 反思 | `reflection_report`、`study_session=COMPLETED` | `reflectionReady`、`masteryAfter`、完成态、Provider 摘要 | `mastery-updated`、`reflection-completed`、`session-completed` |

## 6. 结构化输出要求

### 诊断输出

至少包含：

- `mastery`
- `confidence`
- `prerequisiteGaps`
- `misconceptionTags`
- `needDiscussion`
- `summary`

### 学习规划输出

至少包含：

- `sessionGoal`
- `pathType`
- `prerequisiteRepairItems`
- `discussionFocus`
- `resourceRequirements`
- `exercisePlan`
- `needDiscussion`
- `planningReason`

### 讨论输出

至少包含：

- `discussionFocus`
- `roundNo`
- `speakerAgent`
- `messageType`
- `argumentTitle`
- `argumentContent`
- `evidence`
- `misconceptionTarget`
- `synthesisConclusion`
- `nextAction`

### 资源输出

至少包含：

- `title`
- `explanation`
- `conceptMap`
- `misconceptionCorrection`
- `discussionSummary`
- `resourceType`
- `difficultyLevel`
- `reviewStatus`
- `reviewIssues`
- `retryCount`

### 练习输出

至少包含：

- `questionType`
- `difficultyLevel`
- `questionStem`
- `options`
- `correctAnswer`
- `explanation`
- `misconceptionTarget`

### 反思输出

至少包含：

- `masteryBefore`
- `masteryAfter`
- `correctedMisconceptions`
- `remainingMisconceptions`
- `learningSummary`
- `reflectionQuestions`
- `nextStepSuggestion`
- `exerciseAccuracy`

反思必须依赖真实 `exercise_record`，不能跳过练习记录。

## 7. AI Provider 替换边界

允许 AI 增强：

- 学习规划。
- 深度讨论。
- 资源生成。
- 资源审核。
- 练习生成。
- 反思表达。

不允许 AI 决定：

- 诊断入口事实。
- 学生答案是否正确。
- `exercise_record` 写入事实。
- 掌握度确定性计算结果。

这保证 Agent 协作既有 AI 表达能力，也有可验证学习评估事实。
