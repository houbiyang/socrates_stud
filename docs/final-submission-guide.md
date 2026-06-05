# 最终提交说明

## 1. 提交目标

本提交包用于交付「智学伴 × 苏格拉底」高中物理力学基础学习闭环 MVP，重点证明系统可以稳定演示：

```text
诊断 -> 规划 -> 深度讨论 -> 资源生成 -> 练习提交 -> 判题 -> 掌握度更新 -> 反思报告 -> 会话完成
```

本提交不是扩展新功能，而是冻结当前可演示版本，保证源码、配置、脚本、文档和答辩口径一致。

## 2. 建议提交目录

| 类型 | 路径 | 说明 |
| --- | --- | --- |
| 后端源码 | `src/main/java` | Spring Boot 主流程、Provider、AI 调用层、SSE |
| 后端配置 | `src/main/resources/application.yml` | 只通过环境变量读取敏感配置 |
| 数据库 SQL | `src/main/resources/db/mysql/V1__init_mvp_schema.sql` | MVP 表结构初始化 |
| 前端源码 | `frontend/src` | 学习会话演示控制台 |
| 前端配置 | `frontend/package.json`、`frontend/vite.config.ts` | Vue 3 + Vite + TypeScript |
| 脚本 | `scripts` | 演示、回归、AI 灰度验证、`.env` 启动 |
| 文档 | `docs` | 演示、答辩、架构、Agent、灰度、验收、冻结说明 |
| 配置示例 | `.env.example` | 只包含占位符，不包含真实 Key |
| 忽略规则 | `.gitignore` | 忽略 `.env`、日志、构建产物和依赖目录 |
| 构建文件 | `pom.xml`、`mvnw.cmd`、`.mvn` | 后端构建 |
| 容器文件 | `Dockerfile`、`docker-compose.yml` | 本地部署参考 |
| README | `README.md` | 项目总入口 |

## 3. 不纳入提交内容

以下内容不应纳入最终提交包：

- 本机 `.env`。
- 任何真实 API Key、数据库密码、OSS 密钥。
- `target`。
- `frontend/dist`。
- `frontend/node_modules`。
- `.m2`。
- `.idea`。
- `*.log`。
- 临时验证输出文件。

## 4. 提交前一致性检查

执行以下检查：

```powershell
.\mvnw.cmd clean package
Set-Location frontend
npm install
npm run build
```

回到项目根目录后检查脚本语法：

```powershell
Set-Location ..
powershell -NoProfile -Command "$tokens=$null;$errors=$null;[System.Management.Automation.Language.Parser]::ParseFile((Resolve-Path '.\scripts\demo-mvp-flow.ps1'),[ref]$tokens,[ref]$errors)|Out-Null;$errors.Count"
```

预期脚本语法错误数为 `0`。其余脚本可按同样方式检查。

## 5. 演示前启动顺序

1. 启动 MySQL 8。
2. 初始化或确认 `socrates_study` 数据库。
3. 启动 Redis 7。
4. 确认项目根目录存在本机 `.env`。
5. 启动后端：

```powershell
.\scripts\start-with-env.ps1
```

6. 启动前端：

```powershell
Set-Location frontend
npm run dev
```

7. 访问：

```text
http://127.0.0.1:5173/
```

## 6. 最终演示路径

优先使用前端页面演示：

1. 创建学习会话。
2. 提交诊断答案。
3. 推进学习规划。
4. 推进深度讨论。
5. 生成资源包并展示审核结果。
6. 生成练习题。
7. 提交练习答案。
8. 查看判题、掌握度更新和反思报告。
9. 查看 AI 灰度观测区。
10. 查看 SSE 事件流。

脚本验证使用：

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase24-sse-events.log"
```

## 7. 统一答辩口径

必须明确：

- `DiagnosisProvider=RULE_BASED`。
- 判题方式为 `DETERMINISTIC`。
- 掌握度计算为 `DETERMINISTIC`。
- AI 只增强规划、讨论、资源、审核、练习生成和反思表达。
- AI 失败时 fallback 到 RuleBased Provider。
- `exercise_record` 只能由学生提交答案和确定性判题生成。
- `reflection_report` 必须基于真实 `exercise_record`。

## 8. 交付后风险

- 真实模型输出稳定性依赖供应商，现场建议准备 `AI_ENABLED=false` 兜底演示。
- Redis 未启动会影响会话状态和 SSE 观测。
- MySQL 密码应通过 `.env` 或环境变量配置，不应写入脚本和文档。
- 当前 Provider 使用摘要主要存在 Redis，不改变 MySQL 表结构。
