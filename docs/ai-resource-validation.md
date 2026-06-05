# AI 资源生成与审核小流量验证

## 目标

验证真实模型接入资源生成与资源审核后，完整 MVP 链路仍稳定：

诊断 -> 规划 -> 深度讨论 -> 资源生成 -> 资源审核 -> 练习提交 -> 判题 -> 掌握度更新 -> 反思报告 -> 会话完成。

本轮不接入 `DiagnosisProvider`、`ExerciseProvider`、`ReflectionProvider` 的 AI 能力。

## .env 配置

项目根目录创建 `.env`，不要提交真实密钥。

规则化链路：

```env
AI_ENABLED=false
AI_RESOURCE_ENABLED=false
AI_RESOURCE_REVIEW_ENABLED=false
```

DeepSeek 小流量：

```env
AI_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_PROVIDER=deepseek
AI_FALLBACK_ENABLED=true
DEEPSEEK_BASE_URL=https://api.deepseek.com/v1
DEEPSEEK_API_KEY=
DEEPSEEK_MODEL=deepseek-v4-pro
KIMI_BASE_URL=https://api.moonshot.cn/v1
KIMI_API_KEY=
KIMI_MODEL=kimi-2.5
```

Kimi 小流量：

```env
AI_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_PROVIDER=kimi
AI_FALLBACK_ENABLED=true
KIMI_BASE_URL=https://api.moonshot.cn/v1
KIMI_API_KEY=
KIMI_MODEL=kimi-2.5
```

DeepSeek 失败后尝试 Kimi：

```env
AI_ENABLED=true
AI_RESOURCE_ENABLED=true
AI_RESOURCE_REVIEW_ENABLED=true
AI_PROVIDER=deepseek
AI_FALLBACK_ENABLED=true
DEEPSEEK_BASE_URL=https://invalid.example/v1
DEEPSEEK_API_KEY=
DEEPSEEK_MODEL=deepseek-v4-pro
KIMI_BASE_URL=https://api.moonshot.cn/v1
KIMI_API_KEY=
KIMI_MODEL=kimi-2.5
```

真实 Key 只允许写入本机 `.env`，不要写入文档、脚本、日志或仓库。

## 启动方式

```powershell
.\mvnw.cmd clean package -DskipTests
C:\Users\80644\.jdks\temurin-21\bin\java.exe -jar target\socrates-study-0.0.1-SNAPSHOT.jar
```

如果需要临时端口：

```powershell
C:\Users\80644\.jdks\temurin-21\bin\java.exe -jar target\socrates-study-0.0.1-SNAPSHOT.jar --server.port=18080
```

## 验证脚本

```powershell
.\scripts\verify-ai-resource-flow.ps1 -BaseUrl "http://127.0.0.1:8080/api" -LogPath ".\phase-ai-resource.out.log"
```

脚本会检查：

- 健康检查。
- 创建学习会话。
- 提交诊断答案。
- 推进到资源生成与审核。
- 查询 `resource_bundle`。
- 验证资源字段非空。
- 验证 `retryCount <= 2`。
- 验证后续练习与反思不被破坏。
- 验证 Redis 资源状态。
- 验证 SSE `resource-generated` 与 `resource-reviewed`。

## 预期日志

AI 成功时应看到：

```text
AI Provider 调用开始，provider=deepseek，model=...
AI Provider 响应已接收，provider=deepseek，model=...，responseLength=...
AI 资源生成原始响应摘要，sessionId=...，responseLength=...
AI 资源包 JSON 解析与字段校验通过，sessionId=...
AI 资源审核 JSON 解析与字段校验通过，sessionId=...
```

无 Key 或失败回退时应看到：

```text
AI Provider 缺少 API Key，跳过 provider=deepseek
AI 资源生成失败，自动回退规则化 ResourceProvider
AI 资源审核失败，自动回退规则化 ResourceReviewProvider
```

日志不得出现完整 API Key。

## 验证场景

- 场景 1：`AI_ENABLED=false`，完整链路必须成功，资源和审核走规则 Provider。
- 场景 2：AI 开启但 Key 留空，必须自动回退规则 Provider，完整链路必须成功。
- 场景 3：`AI_PROVIDER=deepseek` 且配置 DeepSeek Key，资源生成和审核尝试走 AI。
- 场景 4：`AI_PROVIDER=kimi` 且配置 Kimi Key，资源生成和审核尝试走 AI。
- 场景 5：DeepSeek 配置故意不可用，Kimi 可用，验证 DeepSeek 失败后尝试 Kimi。
- 场景 6：AI 审核返回失败时，现有流程最多返工 2 次，不允许无限循环。

## 常见失败原因

- `.env` 不在项目根目录。
- 使用了 Java 8 启动，必须使用 Java 21。
- `AI_RESOURCE_ENABLED` 或 `AI_RESOURCE_REVIEW_ENABLED` 未设置为 `true`。
- 供应商模型 ID 与控制台实际模型 ID 不一致。
- AI 返回 Markdown 包裹 JSON、非 JSON、空内容或缺字段，系统会回退规则 Provider。
- MySQL 或 Redis 未启动，完整链路脚本会失败。
