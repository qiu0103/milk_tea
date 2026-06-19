# 为 JMeter 支付压测准备 CSV：每行一个用户 + 一笔待支付订单
# 用法：先启动后端，再执行：
#   .\seed-pay-data.ps1 -Count 50
# 然后在 JMeter 打开 pay_only_test.jmx（仅测支付接口）

param(
    [string]$BaseUrl = "http://localhost:8080",
    [int]$Count = 20,
    [int]$BranchId = 1,
    [int]$ProductId = 22,
    [string]$Password = "Passw0rd!",
    [string]$OutFile = "$PSScriptRoot\pay_orders.csv"
)

$ErrorActionPreference = "Stop"

function Invoke-Api {
    param(
        [string]$Method,
        [string]$Path,
        [string]$Body = $null,
        [string]$Token = $null
    )
    $headers = @{ "Content-Type" = "application/json" }
    if ($Token) { $headers["Authorization"] = "Bearer $Token" }
    $params = @{
        Uri         = "$BaseUrl$Path"
        Method      = $Method
        Headers     = $headers
        ContentType = "application/json; charset=utf-8"
    }
    if ($Body) { $params["Body"] = $Body }
    try {
        return Invoke-RestMethod @params
    } catch {
        $detail = $_.ErrorDetails.Message
        if (-not $detail) { $detail = $_.Exception.Message }
        throw "API $Method $Path failed: $detail"
    }
}

Write-Host "Checking backend at $BaseUrl ..."
try {
    Invoke-WebRequest -Uri "$BaseUrl/api/auth/login" -Method POST -Headers @{ "Content-Type" = "application/json" } -Body '{"username":"health_check","password":"health_check"}' -UseBasicParsing -TimeoutSec 5 | Out-Null
} catch {
    if (-not $_.Exception.Response) {
        throw "Backend not reachable at $BaseUrl. Start backend first."
    }
}

$rows = @("username,password,orderId")
$ts = Get-Date -Format "yyyyMMddHHmmss"

for ($i = 1; $i -le $Count; $i++) {
    $username = "jm_pay_{0:D4}_{1}" -f $i, $ts
    $regBody = @{ username = $username; password = $Password } | ConvertTo-Json -Compress
    Invoke-Api -Method POST -Path "/api/auth/register" -Body $regBody | Out-Null

    $loginBody = @{ username = $username; password = $Password } | ConvertTo-Json -Compress
    $login = Invoke-Api -Method POST -Path "/api/auth/login" -Body $loginBody
    $token = $login.token

    $product = Invoke-Api -Method GET -Path "/api/products/$ProductId`?branchId=$BranchId" -Token $token
    $optionIds = @()
    if ($product.optionGroups) {
        foreach ($g in $product.optionGroups) {
            if ($g.values -and $g.values.Count -gt 0) {
                $optionIds += $g.values[0].id
            }
        }
    }

    $orderBody = @{
        branchId = $BranchId
        lines    = @(@{ productId = $ProductId; quantity = 1; selectedOptionValueIds = $optionIds })
    } | ConvertTo-Json -Compress -Depth 5
    $order = Invoke-Api -Method POST -Path "/api/orders" -Body $orderBody -Token $token

    $rows += "$username,$Password,$($order.id)"
    Write-Host "Prepared order $($order.id) for $username"
}

$rows | Set-Content -Path $OutFile -Encoding UTF8
Write-Host ""
Write-Host "Done. CSV: $OutFile ($Count rows)"
Write-Host "Next: open perf/pay_only_test.jmx in JMeter (pay API only)."
