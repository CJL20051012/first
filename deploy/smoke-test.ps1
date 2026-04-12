param(
  [string]$BackendBaseUrl = "http://localhost:8080",
  [string]$FrontendBaseUrl = "http://localhost:8088",
  [string]$Password = "SmokePass123!"
)

$ErrorActionPreference = "Stop"

function Add-Result {
  param(
    [System.Collections.Generic.List[object]]$Results,
    [string]$Name,
    [bool]$Passed,
    [string]$Detail
  )

  $Results.Add(
    [pscustomobject]@{
      Name = $Name
      Passed = $Passed
      Detail = $Detail
    }
  ) | Out-Null
}

$results = [System.Collections.Generic.List[object]]::new()
$username = "smoke" + (Get-Date -Format "MMddHHmmss")
$jsonHeaders = @{ "Content-Type" = "application/json" }

try {
  $frontendResponse = Invoke-WebRequest -Uri $FrontendBaseUrl -UseBasicParsing
  Add-Result $results "frontend_home" ($frontendResponse.StatusCode -eq 200) ("status=" + $frontendResponse.StatusCode)

  $health = Invoke-RestMethod -Uri "$BackendBaseUrl/actuator/health"
  Add-Result $results "health" ($health.status -eq "UP") ("status=" + $health.status)

  $searchAnonymous =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/search?keyword=600519"
  Add-Result $results "search_600519_anonymous" ($searchAnonymous.code -eq 200 -and $searchAnonymous.data.Count -ge 1) ("count=" + $searchAnonymous.data.Count)

  $detailAnonymous = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/detail/600519"
  Add-Result $results "detail_600519_anonymous" ($detailAnonymous.code -eq 200 -and $detailAnonymous.data.code -eq "600519") ("name=" + $detailAnonymous.data.name)

  $compareBody = @{ codeA = "600519"; codeB = "000858" } | ConvertTo-Json
  $compareAnonymous =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/compare/analyze" -Method Post -Headers $jsonHeaders -Body $compareBody
  Add-Result $results "compare_analyze_anonymous" ($compareAnonymous.code -eq 200) "ok"

  $registerBody = @{ username = $username; password = $Password } | ConvertTo-Json
  $register =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/register" -Method Post -Headers $jsonHeaders -Body $registerBody
  Add-Result $results "register" ($register.code -eq 200) ("user=" + $username)

  $login =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/login" -Method Post -Headers $jsonHeaders -Body $registerBody
  $token = $login.data.token
  Add-Result $results "login" ($login.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($token)) "token=present"

  $authHeaders = @{
    "Content-Type" = "application/json"
    "Authorization" = "Bearer $token"
  }

  $searchAuthenticated =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/search?keyword=000858" -Headers @{ Authorization = "Bearer $token" }
  Add-Result $results "search_000858_authenticated" ($searchAuthenticated.code -eq 200 -and $searchAuthenticated.data.Count -ge 1) ("count=" + $searchAuthenticated.data.Count)

  $trend = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/financial-trend/600519" -Headers @{ Authorization = "Bearer $token" }
  $year = ($trend.data | Select-Object -First 1).year
  Add-Result $results "financial_trend_600519" ($trend.code -eq 200 -and $trend.data.Count -ge 1) ("count=" + $trend.data.Count)

  $financial =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/financial/600519?year=$year" -Headers @{ Authorization = "Bearer $token" }
  Add-Result $results "financial_600519" ($financial.code -eq 200 -and $financial.data.year -eq $year) ("year=" + $financial.data.year)

  $radar =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/compare/radar" -Method Post -Headers $authHeaders -Body $compareBody
  Add-Result $results "compare_radar_authenticated" ($radar.code -eq 200) "ok"

  $aiBody = @{ stockCode = "600519"; year = $year } | ConvertTo-Json
  $ai =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/ai/interpret" -Method Post -Headers $authHeaders -Body $aiBody
  Add-Result $results "ai_interpret_600519" ($ai.code -eq 200 -and $ai.data.content.Length -gt 0) ("length=" + $ai.data.content.Length)

  $favoriteBody = @{ stockCode = "600519"; stockName = "贵州茅台" } | ConvertTo-Json
  $favorite =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/favorite" -Method Post -Headers $authHeaders -Body $favoriteBody
  Add-Result $results "favorite_add" ($favorite.code -eq 200) "ok"

  $favorites =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/favorites" -Headers @{ Authorization = "Bearer $token" }
  $favoritesOk =
    $favorites.code -eq 200 -and (@($favorites.data | Where-Object { $_.stockCode -eq "600519" }).Count -ge 1)
  Add-Result $results "favorites_list" $favoritesOk ("count=" + $favorites.data.Count)

  $history =
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/history" -Headers @{ Authorization = "Bearer $token" }
  $historyOk =
    $history.code -eq 200 -and (@($history.data | Where-Object { $_.stockCode -eq "000858" }).Count -ge 1)
  Add-Result $results "history_list" $historyOk ("count=" + $history.data.Count)
}
catch {
  Add-Result $results "unexpected_exception" $false $_.Exception.Message
}

$results | Format-Table -AutoSize

if (($results | Where-Object { -not $_.Passed }).Count -gt 0) {
  exit 1
}
