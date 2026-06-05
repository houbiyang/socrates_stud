# 智学伴 × 苏格拉底

## 项目简介

智学伴 × 苏格拉底是一个面向高中物理「力学基础」的学习闭环 MVP。

当前版本聚焦「牛顿第二定律」，演示链路为：

```text
诊断 -> 规划 -> 深度讨论 -> 资源生成 -> 练习提交 -> 判题 -> 掌握度更新 -> 反思报告 -> 会话完成
```

项目强调可验证学习过程，而不是普通 AI 问答。AI 只作为 Provider 增强规划、讨论、资源、练习和反思表达；`DiagnosisProvider` 保持规则化，判题和掌握度计算保持确定性。

## 核心功能

- 单学生学习会话创建、推进和查询。
- 规则化结构化诊断。
- 基于诊断生成学习规划。
- 基于 `discussionFocus` 生成深度讨论。
- 基于诊断、规划、讨论生成资源包并审核。
- 基于资源包和误区生成练习题。
- 提交练习答案后写入 `exercise_record`。
- 确定性判题与掌握度更新。
- 基于真实练习记录生成反思报告。
- MySQL 落库、Redis 会话缓存、SSE 事件推送。
- 前端演示页展示完整学习闭环和 AI 灰度观测。
- DeepSeek / Kimi OpenAI-compatible AI Provider 灰度接入。
- AI 失败自动 fallback 到 RuleBased Provider。

## 技术栈

后端：

- Java 21
- Spring Boot 3.4.1
- MyBatis-Flex 1.9.7
- MySQL 8
- Redis 7
- Maven
- SSE
- OpenAI-compatible API

前端：

- Vue 3
- Vite
- TypeScript

AI 供应商：

- DeepSeek
- Kimi

可选对象存储配置：

- 阿里云 OSS 环境变量占位，当前 MVP 不强依赖 OSS。

## 环境要求

- JDK 21。
- Maven Wrapper 可用。
- MySQL 8 已启动。
- Redis 7 已启动。
- Node.js 和 npm 可用。
- Windows PowerShell。

## 目录结构

```text
study
  src/main/java              后端源码
  src/main/resources         后端配置和数据库初始化 SQL
  frontend                   Vue 3 演示页
  docs                       演示、答辩、架构和验收文档
  scripts                    演示和回归验证脚本
  .env.example               AI 配置示例，不包含真实 Key
  .gitignore                 忽略 .env、构建产物和依赖目录
  Dockerfile                 后端容器镜像构建文件
  docker-compose.yml         MySQL、Redis、后端本地编排示例
  pom.xml                    Maven 配置
```

## MySQL 初始化

确认数据库存在：

```powershell
mysql -uroot -p -e "create database if not exists socrates_study default character set utf8mb4;"
```

执行初始化 SQL：

```powershell
mysql -uroot -p socrates_study < src\main\resources\db\mysql\V1__init_mvp_schema.sql
```

默认连接配置位于：

```text
src/main/resources/application.yml
```

## Redis 配置

默认 Redis 配置：

```yaml
spring:
  data:
    redis:
      host: 127.0.0.1
      port: 6379
      database: 0
```

启动后检查：

```powershell
redis-cli PING
```

预期返回：

```text
PONG
```

## .env 配置

复制示例文件：

```powershell
Copy-Item -Path .env.example -Destination .env
```

`.env` 已在 `.gitignore` 中忽略，不要提交真实 API Key。

默认建议：

```env
MYSQL_PASSWORD=
AI_ENABLED=false
AI_FALLBACK_ENABLED=true
AI_PROVIDER=deepseek
```

## AI 开关说明

全局开关：

- `AI_ENABLED`：是否启用 AI。
- `AI_PROVIDER`：主供应商，支持 `deepseek` 或 `kimi`。
- `AI_FALLBACK_ENABLED`：主供应商失败后是否尝试备用供应商。

模块级开关：

- `AI_LEARNING_PLAN_ENABLED`
- `AI_DISCUSSION_ENABLED`
- `AI_RESOURCE_ENABLED`
- `AI_RESOURCE_REVIEW_ENABLED`
- `AI_EXERCISE_ENABLED`
- `AI_REFLECTION_ENABLED`

没有 `AI_DIAGNOSIS_ENABLED`。诊断保持规则化。

必须明确：

```text
DiagnosisProvider=RULE_BASED
判题=DETERMINISTIC
掌握度计算=DETERMINISTIC
```

## DeepSeek / Kimi 配置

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

真实 Key 只允许写入本机 `.env`，不要写入仓库、文档、脚本或日志。

## 阿里云 OSS 配置

当前 MVP 不强依赖 OSS，但交付配置已预留以下环境变量：

```env
ALIYUN_ENDPOINT=
ALIYUN_ACCESS_KEY_ID=
ALIYUN_ACCESS_KEY_SECRET=
ALIYUN_BUCKET_NAME=
```

真实 OSS Key 只允许写入本机 `.env`，不要写入 README、docs、scripts、`.env.example` 或 `application.yml`。

## 后端启动

开发启动：

```powershell
.\mvnw.cmd spring-boot:run
```

使用 `.env` 启动：

```powershell
.\scripts\start-with-env.ps1
```

打包启动：

```powershell
.\mvnw.cmd clean package
java -jar target\socrates-study-0.0.1-SNAPSHOT.jar
```

Docker Compose 启动：

```powershell
docker compose up --build
```

使用 Docker Compose 前必须先创建本机 `.env`，并至少填写 `MYSQL_PASSWORD`。

健康检查：

```powershell
Invoke-RestMethod -Uri "http://127.0.0.1:8080/api/health" -Method Get
```

## 前端启动

```powershell
Set-Location frontend
npm install
npm run dev
```

访问：

```text
http://127.0.0.1:5173/
```

构建检查：

```powershell
npm run build
```

## 演示流程

前端演示：

1. 打开 `http://127.0.0.1:5173/`。
2. 点击 `创建会话`。
3. 提交诊断答案。
4. 逐步推进学习规划、深度讨论、资源生成、练习生成。
5. 提交练习答案。
6. 查看判题记录、掌握度更新和反思报告。
7. 查看 AI 灰度观测区和 SSE 事件流。

脚本演示：

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase22-sse-events.log"
```

AI 灰度回归：

```powershell
.\scripts\verify-ai-full-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\server.out.log"
```

## 关键文档

- [完整演示脚本](docs/demo-script.md)
- [答辩讲解文档](docs/defense-guide.md)
- [系统架构说明](docs/system-architecture.md)
- [Agent 协议说明](docs/agent-protocol.md)
- [AI 灰度与 fallback 说明](docs/ai-gray-and-fallback.md)
- [MVP 验收清单](docs/mvp-acceptance-checklist.md)
- [AI 全链路灰度验证说明](docs/ai-gray-validation.md)
- [回归测试清单](docs/regression-test-checklist.md)
- [最终提交说明](docs/final-submission-guide.md)
- [最终答辩讲稿](docs/final-defense-script.md)
- [最终答辩问答清单](docs/final-qa-checklist.md)
- [版本冻结说明](docs/version-freeze-notes.md)

## 常见问题

### 页面提示尚未提交诊断答案

必须先点击 `提交诊断答案`，再推进到已诊断和规划阶段。

### 查询练习题为空

需要先推进到 `PRACTICING`，确保 `resource_bundle` 和 `exercise_item` 已生成。

### 反思报告为空

这是正常保护。必须先提交练习答案，写入 `exercise_record` 后才能生成最终反思报告。

### AI 没有生效

检查：

- `.env` 是否在项目根目录。
- 后端是否已重启。
- `AI_ENABLED=true`。
- 对应模块级开关是否为 `true`。
- API Key 是否只写在本机 `.env`。

### AI 发生 fallback

常见原因：

- API Key 缺失。
- 模型超时。
- 供应商调用失败。
- AI 返回非 JSON。
- AI JSON 缺少关键字段。

fallback 后 RuleBased Provider 会继续生成结果，完整链路不应失败。

## 安全说明

- `.env` 已被 `.gitignore` 忽略。
- `.env.example` 只保留空 Key。
- `application.yml` 不写死真实 API Key。
- 文档和脚本不得出现真实 API Key。
- 日志不得打印真实 API Key。

## 最小交付检查

```powershell
.\mvnw.cmd test
.\mvnw.cmd clean package
Set-Location frontend
npm run build
```

完整链路检查：

```powershell
.\scripts\demo-mvp-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -SseOutputPath ".\phase22-sse-events.log"
```
