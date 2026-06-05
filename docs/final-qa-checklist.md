# 最终答辩问答清单

## 1. 为什么不是普通聊天机器人

普通聊天机器人主要是即时问答，学习过程不可控、不可验证。

本项目有明确阶段、状态门禁和数据落库：诊断、规划、讨论、资源、练习、判题、反思逐步推进，每一步都有 MySQL、Redis 和 SSE 证据。

## 2. 为什么需要多 Agent

学习闭环中不同任务的目标不同。诊断、规划、讨论、资源生成、审核、练习和反思如果都由一个自由聊天模型完成，职责会混乱，也难以验证。

多 Agent 把职责拆开，每个 Agent 输出结构化结果，便于复用、审计和 fallback。

## 3. 为什么不把诊断交给 AI

诊断是学习链路入口，会影响后续所有结果。当前 MVP 保持 `DiagnosisProvider=RULE_BASED`，可以保证诊断标准稳定、可解释、可重复。

AI 诊断适合后续在有标注数据、题库评测和人工审核机制后再灰度接入。

## 4. 为什么不把判题交给 AI

判题是学习评估事实，不能依赖模型主观判断。

当前判题方式为 `DETERMINISTIC`：学生提交答案后，与 `exercise_item.correctAnswer` 做确定性匹配，然后写入 `exercise_record`。

## 5. 为什么掌握度计算不交给 AI

掌握度会影响学习结论和后续建议，必须可解释。

当前掌握度计算为 `DETERMINISTIC`，基于诊断掌握度、练习正确率和误区命中结果计算。AI 反思只能增强表达，不能随意覆盖确定性事实。

## 6. DeepSeek / Kimi 失败怎么办

系统有 Provider fallback：

- 主供应商失败时，如果 `AI_FALLBACK_ENABLED=true`，可尝试备用供应商。
- 备用供应商仍失败时，回退 RuleBased Provider。
- fallback 不会让学习主链路失败。

## 7. fallback 如何证明有效

可以从三处证明：

- 后端日志记录 AI Provider 使用和 fallback 原因。
- Redis 会话状态保存 Provider 摘要、fallback 阶段和最近错误摘要。
- 前端 AI 灰度观测区展示 AI / RuleBased 状态和 fallback 信息。

也可以运行：

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

## 8. Redis 和 MySQL 各自存什么

MySQL 存持久化学习证据：

- `study_session`
- `diagnosis_report`
- `learning_plan`
- `discussion_turn`
- `resource_bundle`
- `exercise_item`
- `exercise_record`
- `reflection_report`

Redis 存会话运行态和观测摘要：

- 当前阶段。
- ready 标记。
- Provider 使用摘要。
- fallback 阶段和原因。
- 掌握度摘要。
- SSE 状态快照。

## 9. SSE 的作用是什么

SSE 用于把学习阶段变化和关键事件实时推送到前端。评委可以看到系统不是一次性返回静态页面，而是在按阶段推进学习会话。

如果 SSE 暂时断开，仍可通过会话详情接口读取当前状态。

## 10. 为什么要做灰度开关

真实模型有不稳定因素，包括超时、非 JSON、字段缺失和供应商故障。灰度开关允许只启用某个模块，逐步验证 AI 效果。

默认 `AI_ENABLED=false`，可以保证规则化 MVP 链路稳定。

## 11. 这个项目的教育价值是什么

项目关注的是学习过程，而不是给答案。系统先诊断误区，再通过规划、讨论、资源和练习帮助学生修正概念，最后用真实练习记录生成反思。

这比普通问答更接近教学中的形成性评价。

## 12. 当前 MVP 有哪些限制

- 只覆盖高中物理力学基础中的牛顿第二定律。
- 只支持单学生学习会话。
- 不包含教师端。
- 不包含移动端专项适配。
- AI 诊断未接入。
- 题型仍以演示所需的单选或判断为主。
- Provider 审计主要写 Redis，未扩展数据库审计表。

## 13. 如果现场 AI 不稳定，是否影响演示

不影响。可以关闭 AI：

```env
AI_ENABLED=false
```

此时系统全部使用 RuleBased Provider，仍能跑完整学习闭环。前端会明确展示 Provider 状态。

## 14. 如果评委质疑 AI 参与程度不足

答复重点：

AI 已接入规划、讨论、资源、审核、练习生成和反思表达，但评估事实保持确定性。这是教育系统的安全边界，不是能力缺失。

## 15. 如果评委问为什么只做一个知识点

当前阶段是 MVP 验证，目标是证明闭环有效，而不是扩题库规模。牛顿第二定律足够覆盖诊断、误区、讨论、资源、练习和反思的完整路径。
