param(
    [string]$BaseUrl = "http://127.0.0.1:8080/api",
    [string]$SseOutputPath = ".\ai-resource-flow-sse.log",
    [string]$LogPath = "",
    [switch]$SkipPracticeCompletion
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
        throw "AI 资源验证失败：$Message"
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

    Write-Host "4. 提交可触发资源链路的诊断答案"
    Invoke-Api -Path "/sessions/$sessionId/diagnosis/questions" | Out-Null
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

    Write-Host "5. 推进到资源生成与审核完成"
    1..6 | ForEach-Object {
        Invoke-Api -Path "/sessions/$sessionId/advance" -Method "Post" | Out-Null
    }

    Write-Host "6. 查询资源包"
    $resource = Invoke-Api -Path "/sessions/$sessionId/resources"
    Assert-True (-not [string]::IsNullOrWhiteSpace($resource.title)) "资源标题为空"
    Assert-True (-not [string]::IsNullOrWhiteSpace($resource.explanation)) "资源讲解为空"
    Assert-True (-not [string]::IsNullOrWhiteSpace($resource.misconceptionCorrection)) "误区纠偏为空"
    Assert-True (-not [string]::IsNullOrWhiteSpace($resource.discussionSummary)) "讨论总结为空"
    Assert-True ($resource.retryCount -le 2) "资源审核返工次数超过 2"
    Write-Host "resourceTitle=$($resource.title)"
    Write-Host "reviewStatus=$($resource.reviewStatus)"
    Write-Host "retryCount=$($resource.retryCount)"

    if (-not $SkipPracticeCompletion) {
        Write-Host "7. 完成练习与反思，验证资源不破坏后续链路"
        $items = Invoke-Api -Path "/sessions/$sessionId/practice/exercises"
        Assert-True ($items.Count -gt 0) "资源生成后未产生练习题"
        Invoke-Api -Path "/sessions/$sessionId/practice/answers" -Method "Post" -Body @{
            answerDurationSeconds = 60
            answers = @($items | ForEach-Object {
                @{ exerciseItemId = $_.exerciseItemId; submittedAnswer = $_.correctAnswer }
            })
        } | Out-Null
        $reflection = Invoke-Api -Path "/sessions/$sessionId/practice/reflection"
        Assert-True ($reflection.masteryAfter -ge $reflection.masteryBefore) "反思报告掌握度未更新"
        $detail = Invoke-Api -Path "/sessions/$sessionId"
        Assert-True ($detail.state.currentStage -eq "COMPLETED") "完整链路未进入 COMPLETED"
    }

    Write-Host "8. 校验 Redis 资源状态"
    $redisState = redis-cli HGETALL "study:session:state:$sessionId"
    Assert-True ($redisState -contains "resourceReady") "Redis 未包含 resourceReady"
    Assert-True ($redisState -contains "resourceReviewStatus") "Redis 未包含 resourceReviewStatus"
    Assert-True ($redisState -contains "resourceRetryCount") "Redis 未包含 resourceRetryCount"

    Write-Host "9. 校验 SSE 资源事件"
    Start-Sleep -Milliseconds 800
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
    $sseContent = Get-Content -LiteralPath $SseOutputPath -Raw
    foreach ($eventName in @("resource-generated", "resource-reviewed")) {
        Assert-True ($sseContent.Contains("event:$eventName")) "SSE 未捕获事件 $eventName"
    }

    if (-not [string]::IsNullOrWhiteSpace($LogPath) -and (Test-Path -LiteralPath $LogPath)) {
        Write-Host "10. 输出 AI 资源日志摘要"
        Select-String -Path $LogPath -Pattern "AI Provider|AI 资源生成|AI 资源审核|规则化 ResourceProvider|规则化 ResourceReviewProvider" |
            Select-Object -Last 20 |
            ForEach-Object { $_.Line }
    }

    Write-Host "AI 资源小流量验证通过，sessionId=$sessionId"
    Write-Host "MySQL 验证提示：检查 resource_bundle、exercise_item、exercise_record、reflection_report 是否存在同一 sessionId=$sessionId 的数据。"
} finally {
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
}
