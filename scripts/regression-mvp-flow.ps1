param(
    [string]$BaseUrl = "http://127.0.0.1:8080/api",
    [string]$SseOutputPath = ".\phase12-regression-sse.log",
    [string]$MysqlPassword = $env:MYSQL_PASSWORD,
    [switch]$SkipDatabaseCheck,
    [switch]$SkipFrontendBuild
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
        throw "回归校验失败：$Message"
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
        $arguments.Body = ($Body | ConvertTo-Json -Depth 12)
    }
    $response = Invoke-RestMethod @arguments
    Assert-True ($response.code -eq "200") "接口 $Path 返回非成功状态：$($response.message)"
    return $response.data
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
    $tableNames = @(
        "study_session",
        "diagnosis_report",
        "learning_plan",
        "discussion_turn",
        "resource_bundle",
        "exercise_item",
        "exercise_record",
        "reflection_report"
    )
    foreach ($tableName in $tableNames) {
        $line = $output | Select-String -Pattern "$tableName=(\d+)" | Select-Object -Last 1
        Assert-True ($null -ne $line) "MySQL 未返回 $tableName 校验结果"
        $count = [int]$line.Matches[0].Groups[1].Value
        Assert-True ($count -gt 0) "MySQL 表 $tableName 未产生 sessionId=$SessionId 的有效数据"
    }
    $output
}

try {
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

    Write-Host "4. 获取诊断题并提交答案"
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
    Assert-True ($diagnosis.misconceptionTags -contains "FORCE_ACCELERATION_DIRECTION_CONFUSION") "诊断误区标签不符合预期"

    Write-Host "5. 推进到练习阶段"
    1..6 | ForEach-Object {
        Invoke-Api -Path "/sessions/$sessionId/advance" -Method "Post" | Out-Null
    }
    $items = Invoke-Api -Path "/sessions/$sessionId/practice/exercises"
    Assert-True ($items.Count -gt 0) "未生成练习题"

    Write-Host "6. 提交练习答案并生成反思"
    $records = Invoke-Api -Path "/sessions/$sessionId/practice/answers" -Method "Post" -Body @{
        answerDurationSeconds = 60
        answers = @($items | ForEach-Object {
            @{ exerciseItemId = $_.exerciseItemId; submittedAnswer = $_.correctAnswer }
        })
    }
    Assert-True ($records.Count -eq $items.Count) "练习记录数量与练习题数量不一致"
    $reflection = Invoke-Api -Path "/sessions/$sessionId/practice/reflection"
    Assert-True ($reflection.masteryAfter -ge $reflection.masteryBefore) "练习后掌握度未提升"

    Write-Host "7. 校验会话完成"
    $detail = Invoke-Api -Path "/sessions/$sessionId"
    Assert-True ($detail.state.currentStage -eq "COMPLETED") "会话未进入 COMPLETED"
    Assert-True ($detail.state.sessionStatus -eq "COMPLETED") "会话状态未完成"

    Write-Host "8. 校验 Redis"
    $redisState = redis-cli HGETALL "study:session:state:$sessionId"
    Assert-True ($redisState -contains "COMPLETED") "Redis 状态未包含 COMPLETED"
    Assert-True ($redisState -contains "reflectionReady") "Redis 状态未包含 reflectionReady"
    Assert-True ($redisState -contains "exerciseRecordCount") "Redis 状态未包含 exerciseRecordCount"

    Write-Host "9. 校验 SSE"
    Start-Sleep -Milliseconds 800
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
    $sseContent = Get-Content -LiteralPath $SseOutputPath -Raw
    foreach ($eventName in @("connected", "diagnosis-result-generated", "resource-generated", "exercise-answer-submitted", "reflection-completed", "session-completed")) {
        Assert-True ($sseContent.Contains("event:$eventName")) "SSE 未捕获事件 $eventName"
    }

    if (-not $SkipDatabaseCheck) {
        Write-Host "10. 校验 MySQL"
        Invoke-DatabaseEvidence -SessionId $sessionId | Out-Host
    }

    if (-not $SkipFrontendBuild) {
        Write-Host "11. 校验前端构建"
        Push-Location ".\frontend"
        try {
            npm run build
        } finally {
            Pop-Location
        }
    }

    Write-Host "回归验证通过，sessionId=$sessionId"
} finally {
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
}
