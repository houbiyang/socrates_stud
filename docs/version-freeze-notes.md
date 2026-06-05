# 版本冻结说明

## 1. 冻结目标

当前版本冻结为「智学伴 × 苏格拉底」比赛演示版，目标是保证项目可提交、可运行、可演示、可答辩。

冻结后不再新增业务功能，不接入 `DiagnosisProvider` AI，不改数据库结构，不重写主流程。

## 2. 当前建议提交范围

建议提交：

- 后端完整 MVP 主链路。
- 前端学习会话演示控制台。
- MySQL 初始化 SQL。
- Redis 会话状态接入。
- SSE 事件流。
- AI Provider 基础层。
- 学习规划、讨论、资源、审核、练习生成、反思表达的 AI 灰度能力。
- RuleBased Provider 兜底能力。
- 演示脚本、回归脚本、灰度验证脚本。
- README 和 docs 全部交付材料。

## 3. 本次提交包含的模块

后端模块：

- 会话管理。
- 诊断。
- 学习规划。
- 深度讨论。
- 资源生成。
- 资源审核。
- 练习生成。
- 练习提交。
- 确定性判题。
- 掌握度更新。
- 反思报告。
- Provider 摘要和 fallback 观测。

前端模块：

- 学习会话演示页。
- 阶段流程展示。
- 诊断、规划、讨论、资源、练习、反思展示。
- SSE 事件展示。
- AI 灰度观测区。

文档和脚本：

- 演示脚本。
- 答辩讲稿。
- 问答清单。
- 架构说明。
- Agent 协议。
- AI 灰度与 fallback 说明。
- MVP 验收清单。
- 最终提交说明。
- 版本冻结说明。

## 4. 本次提交不包含的模块

- AI DiagnosisProvider。
- 教师端。
- 移动端专项适配。
- 多学生协作。
- 多学科扩展。
- 复杂题库系统。
- 独立 LangGraph 服务。
- 大规模知识图谱可视化。
- 数据库 Provider 审计扩展表。

## 5. 默认关闭的实验性能力

默认建议：

```env
AI_ENABLED=false
AI_LEARNING_PLAN_ENABLED=false
AI_DISCUSSION_ENABLED=false
AI_RESOURCE_ENABLED=false
AI_RESOURCE_REVIEW_ENABLED=false
AI_EXERCISE_ENABLED=false
AI_REFLECTION_ENABLED=false
AI_FALLBACK_ENABLED=true
```

这样可以保证没有 API Key 时，规则化 MVP 链路仍然稳定。

## 6. 答辩时建议开启的 AI 开关

如果现场网络和 Key 稳定，可以开启：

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
```

如果需要降低风险，建议只开启：

```env
AI_ENABLED=true
AI_PROVIDER=deepseek
AI_FALLBACK_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_REFLECTION_ENABLED=true
```

原因：资源和反思更适合展示 AI 表达增强，即使失败也容易解释 fallback。

## 7. 答辩时建议关闭的 AI 开关

必须保持关闭或不存在：

```text
AI_DIAGNOSIS_ENABLED
```

当前系统没有该开关，不接入 AI 诊断。

如现场网络不稳定，建议全部关闭：

```env
AI_ENABLED=false
```

此时系统仍可完整演示。

## 8. 固定事实

答辩和提交材料必须统一：

```text
DiagnosisProvider=RULE_BASED
判题=DETERMINISTIC
掌握度计算=DETERMINISTIC
```

AI 不能生成 `exercise_record`，不能决定学生答案是否正确，不能绕过真实练习记录生成最终反思报告。

## 9. 最终提交核心文件

- `README.md`
- `.env.example`
- `.gitignore`
- `pom.xml`
- `mvnw.cmd`
- `src/main/java`
- `src/main/resources`
- `frontend`
- `scripts`
- `docs`
- `Dockerfile`
- `docker-compose.yml`

## 10. 冻结后允许的改动

仅允许：

- 修正文档错别字。
- 修正脚本路径错误。
- 修正不影响业务逻辑的启动说明。
- 替换本机 `.env` 中的真实配置。

不允许：

- 新增业务模块。
- 接入 AI DiagnosisProvider。
- 修改判题逻辑。
- 修改掌握度计算事实。
- 修改数据库结构。
- 重写前后端主流程。
