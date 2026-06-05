param(
    [string]$EnvPath = ".\.env"
)

$ErrorActionPreference = "Stop"

$projectRoot = Resolve-Path -LiteralPath (Join-Path $PSScriptRoot "..")
$resolvedEnvPath = Resolve-Path -LiteralPath (Join-Path $projectRoot $EnvPath) -ErrorAction SilentlyContinue

if ($null -eq $resolvedEnvPath) {
    throw "未找到 .env 文件，请先复制 .env.example 为 .env 并填写本机配置。"
}

Set-Location $projectRoot

Get-Content -LiteralPath $resolvedEnvPath | ForEach-Object {
    $line = $_.Trim()
    if ([string]::IsNullOrWhiteSpace($line) -or $line.StartsWith("#")) {
        return
    }
    $separatorIndex = $line.IndexOf("=")
    if ($separatorIndex -le 0) {
        return
    }
    $name = $line.Substring(0, $separatorIndex).Trim()
    $value = $line.Substring($separatorIndex + 1).Trim()
    if (($value.StartsWith('"') -and $value.EndsWith('"')) -or ($value.StartsWith("'") -and $value.EndsWith("'"))) {
        $value = $value.Substring(1, $value.Length - 2)
    }
    [Environment]::SetEnvironmentVariable($name, $value, "Process")
}

Write-Host "已加载 .env 环境变量，未输出任何密钥值。"
.\mvnw.cmd spring-boot:run
