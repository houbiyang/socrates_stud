# 智学伴 × 苏格拉底 MVP 演示验收脚本

## 演示目标

稳定跑完一次高中物理「牛顿第二定律」单学生学习会话，演示链路：

诊断 -> 规划 -> 深度讨论 -> 资源生成 -> 练习提交 -> 判题 -> 掌握度更新 -> 反思报告 -> 会话完成。

## 准备条件

- Java 21 可用。
- MySQL 8 已启动，库名 `socrates_study`。
- Redis 7 已启动。
- 已执行 `src/main/resources/db/mysql/V1__init_mvp_schema.sql`。

## 启动方式

```powershell
$env:JAVA_HOME='C:\Users\80644\.jdks\dragonwell-ex-21.0.10'
$env:PATH="$env:JAVA_HOME\bin;$env:PATH"
.\mvnw.cmd spring-boot:run
```

或：

```powershell
.\mvnw.cmd package -DskipTests
java -jar target\socrates-study-0.0.1-SNAPSHOT.jar
```

## 一键演示

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase10-sse-events.log"
```

脚本会输出本次 `sessionId`，并把 SSE 事件写入 `phase10-sse-events.log`。

## 手工接口顺序

1. 健康检查：`GET /api/health`
2. 创建会话：`POST /api/sessions`
3. 订阅 SSE：`GET /api/sessions/{sessionId}/events`
4. 获取诊断题：`GET /api/sessions/{sessionId}/diagnosis/questions`
5. 推进到诊断中：`POST /api/sessions/{sessionId}/advance`
6. 提交诊断答案：`POST /api/sessions/{sessionId}/diagnosis/answers`
7. 重复推进 6 次：`POST /api/sessions/{sessionId}/advance`
8. 查询练习题：`GET /api/sessions/{sessionId}/practice/exercises`
9. 提交练习答案：`POST /api/sessions/{sessionId}/practice/answers`
10. 查询练习记录：`GET /api/sessions/{sessionId}/practice/records`
11. 查询反思报告：`GET /api/sessions/{sessionId}/practice/reflection`
12. 查询会话详情：`GET /api/sessions/{sessionId}`

## 每步预期变化

| 步骤 | MySQL 预期 | Redis 预期 | SSE 预期 |
| --- | --- | --- | --- |
| 创建会话 | `study_session` 新增，`current_stage=CREATED` | `study:session:state:{sessionId}` 新增，`currentStage=CREATED` | 如果已订阅，可收到后续快照 |
| 订阅 SSE | 不变 | 不变 | `connected`、`session-state-snapshot` |
| 获取诊断题 | 不变 | 可写入诊断题准备状态 | `diagnosis-questions-ready` |
| 推进到诊断中 | `study_session.current_stage=DIAGNOSING` | `currentStage=DIAGNOSING` | `session-stage-changed` |
| 提交诊断答案 | `diagnosis_report` 新增，`diagnosis_status=COMPLETED` | `diagnosisReady=true`、掌握度和误区标签写入状态 | `diagnosis-result-generated` |
| 推进到规划完成 | `learning_plan` 新增，`plan_status=GENERATED` | `learningPlanReady=true`、`learningPlanNeedDiscussion` | `session-stage-changed` |
| 推进到讨论完成 | `discussion_turn` 新增，`needDiscussion=true` 时 6 条 | `discussionReady=true`、`discussionMessageCount=6` | `discussion-turn-generated`、`session-stage-changed` |
| 推进到练习中 | `resource_bundle` 新增，`exercise_item` 新增 | `resourceReady=true`、`exerciseReady=true`、`practiceStatus=WAITING_ANSWER` | `resource-generated`、`resource-reviewed`、`exercise-generated` |
| 提交练习答案 | `exercise_record` 新增，`reflection_report` 新增，`study_session.current_stage=COMPLETED` | `exerciseSubmitted=true`、`reflectionReady=true`、`currentStage=COMPLETED`、`masteryAfter` | `exercise-answer-submitted`、`mastery-updated`、`reflection-completed`、`session-completed` |

## MySQL 验收

同一个 `sessionId` 应能关联以下表：

- `study_session.current_stage=COMPLETED`
- `diagnosis_report.diagnosis_status=COMPLETED`
- `learning_plan.plan_status=GENERATED`
- `discussion_turn` 至少 1 条，`needDiscussion=true` 时通常 6 条
- `resource_bundle.resource_status=GENERATED`
- `exercise_item.item_status=PUBLISHED`
- `exercise_record.record_status=COMPLETED`
- `reflection_report.reflection_status=COMPLETED`

如果本机没有 `mysql` 命令，可以使用项目已有 Connector/J 通过只读脚本查询，或直接用会话详情接口核对诊断、规划和讨论摘要。

## Redis 验收

```powershell
redis-cli HGETALL study:session:state:{sessionId}
redis-cli HGETALL study:session:shared:{sessionId}
redis-cli TTL study:session:state:{sessionId}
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
- `practiceStatus=REFLECTION_COMPLETED`
- `masteryBefore`
- `masteryAfter`
- `exerciseRecordCount`
- `exerciseAccuracy`

当前未设置 TTL，`TTL study:session:state:{sessionId}` 预期为 `-1`。

## SSE 验收

实际事件名：

- `connected`
- `session-state-snapshot`
- `session-stage-changed`
- `diagnosis-questions-ready`
- `diagnosis-result-generated`
- `discussion-turn-generated`
- `resource-generated`
- `resource-reviewed`
- `exercise-generated`
- `exercise-answer-submitted`
- `mastery-updated`
- `reflection-completed`
- `session-completed`

检查方式：

```powershell
Get-Content .\phase10-sse-events.log
```

## 失败排查

- 健康检查失败：先查 MySQL、Redis 是否启动。
- 无法提交诊断：确认会话已创建，并使用 `N2L-001`、`N2L-002`、`N2L-003`。
- 没有练习题：确认会话已推进到 `PRACTICING`，并已生成 `resource_bundle`。
- 查询反思为空：这是正常保护，必须先提交练习答案。
- 不能完成会话：检查 `exercise_record` 是否已生成。
