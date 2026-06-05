param(
    [string]$BaseUrl = "http://127.0.0.1:8080/api",
    [string]$SseOutputPath = ".\ai-full-flow-sse.log",
    [string]$LogPath = "",
    [string]$MysqlPassword = $env:MYSQL_PASSWORD,
    [switch]$SkipDatabaseCheck
)

$ErrorActionPreference = "Stop"
$Headers = @{ "Content-Type" = "application/json" }
$sseProcess = $null

function Assert-True {
    param(
        [bool]$Condition,
        [string]$Message
    )
    if (-not $Condition) {
        throw "AI 全链路灰度验证失败：$Message"
    }
}

function Invoke-Api {
    param(
        [string]$Path,
        [string]$Method = "Get",
        [object]$Body = $null
    )
    $arguments = @{
        Uri = "$BaseUrl$Path"
        Method = $Method
        Headers = $Headers
    }
    if ($null -ne $Body) {
        $arguments.Body = ($Body | ConvertTo-Json -Depth 16)
    }
    $response = Invoke-RestMethod @arguments
    Assert-True ($response.code -eq "200") "接口 $Path 返回非成功状态：$($response.message)"
    return $response.data
}

function Convert-RedisHashToMap {
    param([object[]]$Values)

    $hash = @{}
    for ($index = 0; $index -lt $Values.Count; $index += 2) {
        if ($index + 1 -lt $Values.Count) {
            $hash[[string]$Values[$index]] = [string]$Values[$index + 1]
        }
    }
    return $hash
}

function Invoke-DatabaseEvidence {
    param([long]$SessionId)

    Assert-True (-not [string]::IsNullOrWhiteSpace($MysqlPassword)) "未设置 MYSQL_PASSWORD，无法执行 MySQL 证据校验"
    $env:SCRIPT_MYSQL_PASSWORD = $MysqlPassword

    $mavenRepositoryCandidates = @(
        ".\.m2\repository\com\mysql",
        "$env:USERPROFILE\.m2\repository\com\mysql"
    ) | Where-Object { Test-Path -LiteralPath $_ }
    $connectorJar = $mavenRepositoryCandidates |
        ForEach-Object { Get-ChildItem -Path $_ -Recurse -Filter "mysql-connector-j-*.jar" } |
        Select-Object -First 1 -ExpandProperty FullName
    Assert-True (-not [string]::IsNullOrWhiteSpace($connectorJar)) "未找到 MySQL Connector/J"

    $javaSource = @"
import java.sql.*;

String url = "jdbc:mysql://127.0.0.1:3306/socrates_study?useUnicode=true&characterEncoding=UTF-8&serverTimezone=Asia/Shanghai&useSSL=false&allowPublicKeyRetrieval=true";
String user = "root";
String password = System.getenv("SCRIPT_MYSQL_PASSWORD");
long sessionId = $SessionId;
Class.forName("com.mysql.cj.jdbc.Driver");
try (Connection connection = DriverManager.getConnection(url, user, password)) {
    String[] queries = new String[] {
        "select 'study_session' table_name, count(*) row_count from study_session where id = ? and current_stage = 'COMPLETED'",
        "select 'diagnosis_report' table_name, count(*) row_count from diagnosis_report where study_session_id = ? and diagnosis_status = 'COMPLETED'",
        "select 'learning_plan' table_name, count(*) row_count from learning_plan where study_session_id = ? and plan_status = 'GENERATED'",
        "select 'discussion_turn' table_name, count(*) row_count from discussion_turn where study_session_id = ?",
        "select 'resource_bundle' table_name, count(*) row_count from resource_bundle where study_session_id = ? and resource_status = 'GENERATED'",
        "select 'exercise_item' table_name, count(*) row_count from exercise_item where resource_bundle_id in (select id from resource_bundle where study_session_id = ?)",
        "select 'exercise_record' table_name, count(*) row_count from exercise_record where study_session_id = ? and record_status = 'COMPLETED'",
        "select 'reflection_report' table_name, count(*) row_count from reflection_report where study_session_id = ? and reflection_status = 'COMPLETED'"
    };
    for (String sql : queries) {
        try (PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setLong(1, sessionId);
            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    System.out.println(resultSet.getString("table_name") + "=" + resultSet.getLong("row_count"));
                }
            }
        }
    }
}
"@
    $output = $javaSource | jshell --class-path $connectorJar
    foreach ($tableName in @("study_session", "diagnosis_report", "learning_plan", "discussion_turn", "resource_bundle", "exercise_item", "exercise_record", "reflection_report")) {
        $line = $output | Select-String -Pattern "$tableName=(\d+)" | Select-Object -Last 1
        Assert-True ($null -ne $line) "MySQL 未返回 $tableName 校验结果"
        $count = [int]$line.Matches[0].Groups[1].Value
        Assert-True ($count -gt 0) "MySQL 表 $tableName 未产生 sessionId=$SessionId 的有效数据"
    }
    $output
}

try {
    Write-Host "0. 当前灰度配置提示"
    Write-Host "AI_ENABLED=$env:AI_ENABLED"
    Write-Host "AI_PROVIDER=$env:AI_PROVIDER"
    Write-Host "AI_LEARNING_PLAN_ENABLED=$env:AI_LEARNING_PLAN_ENABLED"
    Write-Host "AI_DISCUSSION_ENABLED=$env:AI_DISCUSSION_ENABLED"
    Write-Host "AI_RESOURCE_ENABLED=$env:AI_RESOURCE_ENABLED"
    Write-Host "AI_RESOURCE_REVIEW_ENABLED=$env:AI_RESOURCE_REVIEW_ENABLED"
    Write-Host "AI_EXERCISE_ENABLED=$env:AI_EXERCISE_ENABLED"
    Write-Host "AI_REFLECTION_ENABLED=$env:AI_REFLECTION_ENABLED"

    Write-Host "1. 健康检查"
    $health = Invoke-Api -Path "/health"
    Assert-True ($health.status -eq "UP") "健康检查不是 UP"

    Write-Host "2. 创建学习会话"
    $session = Invoke-Api -Path "/sessions" -Method "Post" -Body @{}
    $sessionId = [long]$session.studySessionId
    Assert-True ($sessionId -gt 0) "未获取到 sessionId"
    Write-Host "sessionId=$sessionId"

    Write-Host "3. 订阅 SSE"
    Remove-Item -LiteralPath $SseOutputPath -ErrorAction SilentlyContinue
    $sseProcess = Start-Process -FilePath "curl.exe" `
        -ArgumentList @("-N", "$BaseUrl/sessions/$sessionId/events", "--output", $SseOutputPath) `
        -PassThru `
        -WindowStyle Hidden
    Start-Sleep -Milliseconds 800

    Write-Host "4. 规则化诊断"
    $questions = Invoke-Api -Path "/sessions/$sessionId/diagnosis/questions"
    Assert-True ($questions.questions.Count -ge 3) "诊断题数量不足"
    Invoke-Api -Path "/sessions/$sessionId/advance" -Method "Post" | Out-Null
    $diagnosis = Invoke-Api -Path "/sessions/$sessionId/diagnosis/answers" -Method "Post" -Body @{
        targetKnowledgePointId = 1
        answers = @(
            @{ questionCode = "N2L-001"; selectedOptionCode = "B" },
            @{ questionCode = "N2L-002"; selectedOptionCode = "A" },
            @{ questionCode = "N2L-003"; selectedOptionCode = "A" }
        )
    }
    Assert-True ($diagnosis.needDiscussion -eq $true) "诊断结果未触发深度讨论"

    Write-Host "5. 推进规划、讨论、资源、练习生成"
    1..6 | ForEach-Object {
        Invoke-Api -Path "/sessions/$sessionId/advance" -Method "Post" | Out-Null
    }
    $items = Invoke-Api -Path "/sessions/$sessionId/practice/exercises"
    Assert-True ($items.Count -gt 0) "未生成练习题"

    Write-Host "6. 提交练习答案，验证确定性判题和反思"
    $records = Invoke-Api -Path "/sessions/$sessionId/practice/answers" -Method "Post" -Body @{
        answerDurationSeconds = 60
        answers = @($items | ForEach-Object {
            @{ exerciseItemId = $_.exerciseItemId; submittedAnswer = $_.correctAnswer }
        })
    }
    Assert-True ($records.Count -eq $items.Count) "练习记录数量与练习题数量不一致"
    foreach ($record in $records) {
        Assert-True ($record.correct -eq $true) "提交 correctAnswer 后判题结果不是正确，exerciseItemId=$($record.exerciseItemId)"
    }
    $reflection = Invoke-Api -Path "/sessions/$sessionId/practice/reflection"
    Assert-True ($reflection.masteryAfter -ge $reflection.masteryBefore) "反思报告掌握度未按确定性结果更新"

    Write-Host "7. 校验会话完成"
    $detail = Invoke-Api -Path "/sessions/$sessionId"
    Assert-True ($detail.state.currentStage -eq "COMPLETED") "会话未进入 COMPLETED"
    Assert-True ($detail.state.sessionStatus -eq "COMPLETED") "会话状态未完成"

    Write-Host "8. 校验 Redis Provider 摘要"
    $redisValues = redis-cli HGETALL "study:session:state:$sessionId"
    $redisState = Convert-RedisHashToMap -Values $redisValues
    foreach ($key in @("diagnosisProvider", "learningPlanProvider", "discussionProvider", "resourceProvider", "resourceReviewProvider", "exerciseProvider", "reflectionProvider")) {
        Assert-True ($redisState.ContainsKey($key)) "Redis 未包含 Provider 摘要字段 $key"
        Write-Host "$key=$($redisState[$key])"
    }
    Write-Host "fallbackStages=$($redisState['fallbackStages'])"
    Write-Host "lastAiErrorSummary=$($redisState['lastAiErrorSummary'])"
    Assert-True ($redisState["diagnosisProvider"] -eq "RULE_BASED") "DiagnosisProvider 不应接入 AI"
    Assert-True ($redisState["exerciseSubmitted"] -eq "true") "Redis 未记录 exerciseSubmitted=true"
    Assert-True ($redisState["reflectionReady"] -eq "true") "Redis 未记录 reflectionReady=true"

    Write-Host "9. 校验 SSE 事件"
    Start-Sleep -Milliseconds 800
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
    $sseContent = Get-Content -LiteralPath $SseOutputPath -Raw
    foreach ($eventName in @("connected", "diagnosis-result-generated", "learning-plan-generated", "discussion-turn-generated", "resource-generated", "resource-reviewed", "exercise-generated", "exercise-answer-submitted", "reflection-completed", "session-completed")) {
        Assert-True ($sseContent.Contains("event:$eventName")) "SSE 未捕获事件 $eventName"
    }
    Write-Host "SSE 关键事件已捕获"

    if (-not $SkipDatabaseCheck) {
        Write-Host "10. 校验 MySQL 完整链路表"
        Invoke-DatabaseEvidence -SessionId $sessionId | Out-Host
    }

    if (-not [string]::IsNullOrWhiteSpace($LogPath) -and (Test-Path -LiteralPath $LogPath)) {
        Write-Host "11. 输出 Provider 与 fallback 日志摘要"
        Select-String -Path $LogPath -Pattern "AI Provider|AI 学习规划|AI 深度讨论|AI 资源生成|AI 资源审核|AI 练习生成|AI 反思|自动回退|JSON 解析|字段校验|RULE_BASED" |
            Select-Object -Last 60 |
            ForEach-Object { $_.Line }
    }

    Write-Host "AI 全链路灰度验证通过，sessionId=$sessionId"
    Write-Host "前端验收提示：打开演示页，使用同一 sessionId 或重新跑一轮，确认规划、讨论、资源、练习、反思和 SSE 事件展示正常。"
} finally {
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
}
