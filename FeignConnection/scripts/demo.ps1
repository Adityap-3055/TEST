param(
  [string]$BaseUrl = "http://localhost:8080"
)

Write-Host "== Success scenario =="
Invoke-RestMethod "$BaseUrl/api/orders/sku-123?requestId=ok-1" | ConvertTo-Json -Depth 8

Write-Host "`n== Retry then success (failUntil=2) =="
Invoke-RestMethod "$BaseUrl/api/orders/sku-123?requestId=retry-1&failUntil=2" | ConvertTo-Json -Depth 8

Write-Host "`n== Timeout scenario (delayMs=3000) =="
try {
  Invoke-RestMethod "$BaseUrl/api/orders/sku-123?requestId=slow-1&delayMs=3000" | ConvertTo-Json -Depth 8
} catch {
  if ($_.Exception.Response -and $_.Exception.Response.GetResponseStream()) {
    $reader = New-Object System.IO.StreamReader($_.Exception.Response.GetResponseStream())
    $reader.BaseStream.Position = 0
    $reader.DiscardBufferedData()
    Write-Host ($reader.ReadToEnd())
  } else {
    Write-Host $_.Exception.Message
  }
}

Write-Host "`n== Circuit breaker scenario (repeated transient failures) =="
for ($i = 1; $i -le 7; $i++) {
  $result = Invoke-RestMethod "$BaseUrl/api/orders/sku-123?requestId=cb-$i&failUntil=999"
  Write-Host "Call $i => orderStatus=$($result.orderStatus), stockState=$($result.catalogItem.stockState)"
}

