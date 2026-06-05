param(
    [string]$BaseUrl = "http://127.0.0.1:8080/api",
    [string]$SseOutputPath = ".\phase10-sse-events.log"
)

$ErrorActionPreference = "Stop"
$Headers = @{ "Content-Type" = "application/json" }
$sseProcess = $null

try {
    Write-Host "1. 健康检查"
    Invoke-RestMethod -Uri "$BaseUrl/health" -Method Get | ConvertTo-Json -Depth 8

    Write-Host "2. 创建学习会话"
    $session = (Invoke-RestMethod -Uri "$BaseUrl/sessions" -Method Post -Headers $Headers -Body "{}").data
    $sessionId = $session.studySessionId
    Write-Host "sessionId=$sessionId"

    Write-Host "3. 订阅 SSE 事件"
    Remove-Item -LiteralPath $SseOutputPath -ErrorAction SilentlyContinue
    $sseProcess = Start-Process -FilePath "curl.exe" `
        -ArgumentList @("-N", "$BaseUrl/sessions/$sessionId/events", "--output", $SseOutputPath) `
        -PassThru `
        -WindowStyle Hidden
    Start-Sleep -Milliseconds 800
    Write-Host "SSE 输出文件：$SseOutputPath"

    Write-Host "4. 获取诊断题"
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/diagnosis/questions" -Method Get | ConvertTo-Json -Depth 8

    Write-Host "5. 推进到诊断中"
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/advance" -Method Post | ConvertTo-Json -Depth 8

    Write-Host "6. 提交诊断答案，触发 needDiscussion=true"
    $diagnosisAnswers = @{
        targetKnowledgePointId = 1
        answers = @(
            @{ questionCode = "N2L-001"; selectedOptionCode = "B" },
            @{ questionCode = "N2L-002"; selectedOptionCode = "A" },
            @{ questionCode = "N2L-003"; selectedOptionCode = "A" }
        )
    } | ConvertTo-Json -Depth 8
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/diagnosis/answers" -Method Post -Headers $Headers -Body $diagnosisAnswers | ConvertTo-Json -Depth 8

    Write-Host "7. 推进到 PRACTICING：诊断 -> 规划 -> 讨论 -> 资源 -> 练习题"
    1..6 | ForEach-Object {
        Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/advance" -Method Post | ConvertTo-Json -Depth 8
    }

    Write-Host "8. 查询练习题"
    $items = (Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/practice/exercises" -Method Get).data
    $items | ConvertTo-Json -Depth 8

    Write-Host "9. 提交练习答案，写入 exercise_record 并生成 reflection_report"
    $submitBody = @{
        answerDurationSeconds = 60
        answers = @($items | ForEach-Object {
            @{ exerciseItemId = $_.exerciseItemId; submittedAnswer = $_.correctAnswer }
        })
    } | ConvertTo-Json -Depth 8
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/practice/answers" -Method Post -Headers $Headers -Body $submitBody | ConvertTo-Json -Depth 8

    Write-Host "10. 查询练习记录"
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/practice/records" -Method Get | ConvertTo-Json -Depth 8

    Write-Host "11. 查询反思报告"
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId/practice/reflection" -Method Get | ConvertTo-Json -Depth 8

    Write-Host "12. 查询会话详情"
    Invoke-RestMethod -Uri "$BaseUrl/sessions/$sessionId" -Method Get | ConvertTo-Json -Depth 8

    Start-Sleep -Milliseconds 800
    Write-Host "13. Redis 状态检查命令"
    Write-Host "redis-cli HGETALL study:session:state:$sessionId"
    Write-Host "redis-cli HGETALL study:session:shared:$sessionId"
    Write-Host "redis-cli TTL study:session:state:$sessionId"

    Write-Host "14. SSE 事件文件"
    Write-Host $SseOutputPath

    Write-Host "演示完成，sessionId=$sessionId"
} finally {
    if ($null -ne $sseProcess -and -not $sseProcess.HasExited) {
        Stop-Process -Id $sseProcess.Id -Force
    }
}
