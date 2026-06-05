# 智学伴 × 苏格拉底完整演示脚本

## 演示目标

本演示用于稳定展示高中物理「牛顿第二定律」单学生学习闭环：

诊断 -> 规划 -> 深度讨论 -> 资源生成 -> 练习提交 -> 判题 -> 掌握度更新 -> 反思报告 -> 会话完成。

演示重点：

- 诊断结果驱动学习规划，不是固定模板。
- 学习规划中的 `discussionFocus` 驱动深度讨论。
- 诊断、规划、讨论结果共同驱动资源包。
- 资源包和误区标签驱动练习题。
- 反思报告必须基于真实 `exercise_record`。
- AI Provider 可灰度启用，失败自动 fallback 到 RuleBased Provider。
- `DiagnosisProvider=RULE_BASED`，判题和掌握度计算保持 `DETERMINISTIC`。

## 启动准备

### 1. MySQL

确认 MySQL 8 已启动，数据库为 `socrates_study`。

```powershell
mysql -uroot -p -e "show databases;"
```

如需初始化表结构，执行：

```powershell
mysql -uroot -p socrates_study < src\main\resources\db\mysql\V1__init_mvp_schema.sql
```

### 2. Redis

确认 Redis 7 已启动。

```powershell
redis-cli PING
```

预期返回：

```text
PONG
```

### 3. AI 配置

默认演示建议先使用规则兜底链路，保证稳定：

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

如需演示 AI 灰度，将项目根目录 `.env` 改为：

```env
AI_ENABLED=true
AI_PROVIDER=deepseek
AI_FALLBACK_ENABLED=true
AI_LEARNING_PLAN_ENABLED=true
AI_DISCUSSION_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_EXERCISE_ENABLED=true
AI_REFLECTION_ENABLED=true
DEEPSEEK_BASE_URL=https://api.deepseek.com/v1
DEEPSEEK_API_KEY=
DEEPSEEK_MODEL=deepseek-v4-pro
KIMI_BASE_URL=https://api.moonshot.cn/v1
KIMI_API_KEY=
KIMI_MODEL=kimi-2.5
```

`.env` 修改后必须重启后端。
真实 Key 只允许写入本机 `.env`，不要写入文档、脚本、日志或仓库。

### 4. 后端启动

```powershell
.\mvnw.cmd spring-boot:run
```

或：

```powershell
.\mvnw.cmd package -DskipTests
java -jar target\socrates-study-0.0.1-SNAPSHOT.jar
```

健康检查：

```powershell
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/health" -Method Get
```

### 5. 前端启动

```powershell
Set-Location frontend
npm run dev
```

访问：

```text
http://127.0.0.1:5173/
```

## 前端演示步骤

1. 打开前端演示页。
2. 确认第一屏是学习会话演示控制台。
3. 确认 AI 灰度观测区显示：
   - `DiagnosisProvider=RULE_BASED`
   - `判题=DETERMINISTIC`
   - `掌握度计算=DETERMINISTIC`
4. 点击 `创建会话`。
5. 等待诊断题加载。
6. 点击 `提交诊断答案`。
7. 点击 `推进下一阶段`，进入规划。
8. 再次推进，生成学习规划。
9. 继续推进，进入并完成深度讨论。
10. 继续推进，生成并审核资源包，同时生成练习题。
11. 查看资源包和练习题。
12. 点击 `提交练习答案`。
13. 查看判题记录、掌握度更新和反思报告。
14. 查看 SSE 事件区是否包含完整阶段事件。
15. 查看 AI 灰度观测区的 Provider、fallback 阶段和 fallback 原因。

## 每一步预期结果

| 步骤 | 前端展示 | MySQL 变化 | Redis 变化 | SSE 事件 |
| --- | --- | --- | --- | --- |
| 创建会话 | 显示 `sessionId`，阶段为 `CREATED` | `study_session` 新增 | `study:session:state:{sessionId}` 新增 | `session-stage-changed` |
| 获取诊断题 | 诊断题卡片出现 | 不强制新增 | 可写诊断题准备状态 | `diagnosis-questions-ready` |
| 提交诊断答案 | 诊断结果卡片出现 | `diagnosis_report` 新增 | `diagnosisReady=true`，`diagnosisProvider=RULE_BASED` | `diagnosis-result-generated` |
| 生成规划 | 学习规划卡片出现 | `learning_plan` 新增 | `learningPlanReady=true`，`learningPlanProvider=...` | `learning-plan-generated` |
| 生成讨论 | 讨论轮次列表出现 | `discussion_turn` 新增 | `discussionReady=true`，`discussionProvider=...` | `discussion-turn-generated` |
| 生成资源和练习 | 资源包、练习题出现 | `resource_bundle`、`exercise_item` 新增 | `resourceReady=true`，`exerciseReady=true` | `resource-generated`、`resource-reviewed`、`exercise-generated` |
| 提交练习 | 判题记录出现 | `exercise_record` 新增 | `exerciseSubmitted=true` | `exercise-answer-submitted` |
| 生成反思 | 反思报告出现，阶段完成 | `reflection_report` 新增，`study_session.current_stage=COMPLETED` | `reflectionReady=true`，`currentStage=COMPLETED` | `mastery-updated`、`reflection-completed`、`session-completed` |

## 接口调用证据

可使用脚本一次性跑完整链路：

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase21-sse-events.log"
```

AI 灰度验证：

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

## MySQL 验收证据

同一个 `sessionId` 应关联以下表：

- `study_session`
- `diagnosis_report`
- `learning_plan`
- `discussion_turn`
- `resource_bundle`
- `exercise_item`
- `exercise_record`
- `reflection_report`

核心状态：

- `study_session.current_stage=COMPLETED`
- `diagnosis_report.diagnosis_status=COMPLETED`
- `learning_plan.plan_status=GENERATED`
- `resource_bundle.resource_status=GENERATED`
- `exercise_item.item_status=PUBLISHED`
- `exercise_record.record_status=COMPLETED`
- `reflection_report.reflection_status=COMPLETED`

## Redis 验收证据

```powershell
redis-cli HGETALL study:session:state:{sessionId}
redis-cli HGETALL study:session:shared:{sessionId}
```

关键字段：

- `currentStage=COMPLETED`
- `sessionStatus=COMPLETED`
- `diagnosisReady=true`
- `learningPlanReady=true`
- `discussionReady=true`
- `resourceReady=true`
- `exerciseReady=true`
- `exerciseSubmitted=true`
- `reflectionReady=true`
- `diagnosisProvider=RULE_BASED`
- `learningPlanProvider=AI:...` 或 `RULE_BASED`
- `discussionProvider=AI:...` 或 `RULE_BASED`
- `resourceProvider=AI:...` 或 `RULE_BASED`
- `resourceReviewProvider=AI:...` 或 `RULE_BASED`
- `exerciseProvider=AI:...` 或 `RULE_BASED`
- `reflectionProvider=AI:...` 或 `RULE_BASED`
- `fallbackStages`
- `lastAiErrorSummary`

## SSE 验收证据

前端事件区或 `phase21-sse-events.log` 中应包含：

- `connected`
- `session-state-snapshot`
- `session-stage-changed`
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

## 兜底演示

### AI 全关闭

`.env`：

```env
AI_ENABLED=false
```

预期：

- 完整链路仍能跑通。
- 前端 Provider 状态显示 `RULE_BASED`。
- `DiagnosisProvider=RULE_BASED`。
- `判题=DETERMINISTIC`。
- `掌握度计算=DETERMINISTIC`。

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

- AI Provider 尝试失败。
- 自动 fallback 到 RuleBased Provider。
- 前端显示 fallback 阶段和 `AI Provider 未配置可用 API Key`。
- 完整链路仍能完成。

## 演示失败排查

- 前端提示未提交诊断：先提交诊断答案，再推进。
- 查询练习题为空：确认已推进到 `PRACTICING`，并已生成资源包。
- 反思报告为空：必须先提交练习答案。
- Provider 一直未执行：阶段未推进到对应模块，或模块 AI 开关未打开。
- fallback 频繁出现：检查 API Key、模型名、供应商 Base URL、模型输出 JSON 格式。
