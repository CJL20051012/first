param(
  [string]$BackendBaseUrl = "http://localhost:8080",
  [string]$FrontendBaseUrl = "http://localhost:8088",
  [string]$Password = "SmokePass123!",
  [string]$AdminUsername = $env:APP_ADMIN_USERNAME,
  [string]$AdminPassword = $env:APP_ADMIN_PASSWORD
)

$ErrorActionPreference = "Stop"

if ([string]::IsNullOrWhiteSpace($AdminUsername)) {
  $AdminUsername = "admin"
}

if ([string]::IsNullOrWhiteSpace($AdminPassword)) {
  $AdminPassword = "change-me-admin-password"
}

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

function Get-RecordCount {
  param($PageResult)

  if ($null -eq $PageResult -or $null -eq $PageResult.records) {
    return 0
  }

  return @($PageResult.records).Count
}

$results = [System.Collections.Generic.List[object]]::new()
$username = "smoke" + (Get-Date -Format "MMddHHmmss")
$jsonHeaders = @{ "Content-Type" = "application/json" }

try {
  $frontendResponse = Invoke-WebRequest -Uri $FrontendBaseUrl -UseBasicParsing
  Add-Result $results "frontend_home" ($frontendResponse.StatusCode -eq 200) ("status=" + $frontendResponse.StatusCode)

  $health = Invoke-RestMethod -Uri "$BackendBaseUrl/actuator/health"
  Add-Result $results "health" ($health.status -eq "UP") ("status=" + $health.status)

  $searchAnonymous = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/search?keyword=600519"
  Add-Result $results "search_600519_anonymous" ($searchAnonymous.code -eq 200 -and $searchAnonymous.data.Count -ge 1) ("count=" + $searchAnonymous.data.Count)

  $screenerAnonymous = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/screener?keyword=600519&page=1&size=10"
  Add-Result $results "screener_600519_anonymous" ($screenerAnonymous.code -eq 200 -and (Get-RecordCount $screenerAnonymous.data) -ge 1) ("count=" + (Get-RecordCount $screenerAnonymous.data))

  $detailAnonymous = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/detail/600519"
  Add-Result $results "detail_600519_anonymous" ($detailAnonymous.code -eq 200 -and $detailAnonymous.data.code -eq "600519") ("name=" + $detailAnonymous.data.name)

  $trend = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/financial-trend/600519"
  $year = ($trend.data | Select-Object -Last 1).year
  Add-Result $results "financial_trend_600519" ($trend.code -eq 200 -and $trend.data.Count -ge 1) ("count=" + $trend.data.Count)

  $researchReport = Invoke-RestMethod -Uri "$BackendBaseUrl/api/research/report/600519?year=$year"
  Add-Result $results "research_report_generate_anonymous" ($researchReport.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($researchReport.data.summary)) "ok"

  $compareBody = @{ codeA = "600519"; codeB = "000858"; year = $year } | ConvertTo-Json
  $compareAnonymous = Invoke-RestMethod -Uri "$BackendBaseUrl/api/compare/analyze" -Method Post -Headers $jsonHeaders -Body $compareBody
  Add-Result $results "compare_analyze_anonymous" ($compareAnonymous.code -eq 200) "ok"

  $registerBody = @{ username = $username; password = $Password } | ConvertTo-Json
  $register = Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/register" -Method Post -Headers $jsonHeaders -Body $registerBody
  Add-Result $results "register" ($register.code -eq 200) ("user=" + $username)

  $login = Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/login" -Method Post -Headers $jsonHeaders -Body $registerBody
  $token = $login.data.token
  Add-Result $results "login" ($login.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($token)) "token=present"

  $authHeaders = @{
    "Content-Type" = "application/json"
    "Authorization" = "Bearer $token"
  }
  $favoriteBody = @{ stockCode = "600519"; stockName = "Moutai" } | ConvertTo-Json
  $favorite = Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/favorite" -Method Post -Headers $authHeaders -Body $favoriteBody
  Add-Result $results "favorite_add" ($favorite.code -eq 200) "ok"

  $noteBody = @{
    stockCode = "600519"
    tags = "high-roe,cashflow"
    note = "smoke-test-note"
    researchStatus = "watching"
  } | ConvertTo-Json
  $note = Invoke-RestMethod -Uri "$BackendBaseUrl/api/research/note" -Method Post -Headers $authHeaders -Body $noteBody
  Add-Result $results "research_note_save" ($note.code -eq 200) "ok"

  $favorites = Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/favorites?page=1&size=20" -Headers @{ Authorization = "Bearer $token" }
  $favoritesOk = $favorites.code -eq 200 -and (@($favorites.data.records | Where-Object { $_.stockCode -eq "600519" }).Count -ge 1)
  Add-Result $results "favorites_page" $favoritesOk ("count=" + (Get-RecordCount $favorites.data))

  $searchAuthenticated = Invoke-RestMethod -Uri "$BackendBaseUrl/api/stock/search?keyword=000858" -Headers @{ Authorization = "Bearer $token" }
  Add-Result $results "search_000858_authenticated" ($searchAuthenticated.code -eq 200 -and $searchAuthenticated.data.Count -ge 1) ("count=" + $searchAuthenticated.data.Count)

  $history = Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/history?page=1&size=20" -Headers @{ Authorization = "Bearer $token" }
  $historyOk = $history.code -eq 200 -and (@($history.data.records | Where-Object { $_.stockCode -eq "000858" }).Count -ge 1)
  Add-Result $results "history_page" $historyOk ("count=" + (Get-RecordCount $history.data))

  $reportForSave = @{
    summary = "smoke summary"
    companyProfile = "smoke company profile"
    financialHighlights = "smoke financial highlights"
    growthAnalysis = "smoke growth analysis"
    cashflowAnalysis = "smoke cashflow analysis"
    riskSignals = "smoke risk signals"
    aiConclusion = "smoke ai conclusion"
  }
  $saveReportBody = @{
    stockCode = "600519"
    year = $year
    report = $reportForSave
  } | ConvertTo-Json -Depth 8
  $saveReport = Invoke-RestMethod -Uri "$BackendBaseUrl/api/research/report/save" -Method Post -Headers $authHeaders -Body $saveReportBody
  Add-Result $results "research_report_save" ($saveReport.code -eq 200) "ok"

  $reports = Invoke-RestMethod -Uri "$BackendBaseUrl/api/research/reports?page=1&size=20" -Headers @{ Authorization = "Bearer $token" }
  $reportsOk = $reports.code -eq 200 -and (@($reports.data.records | Where-Object { $_.stockCode -eq "600519" }).Count -ge 1)
  Add-Result $results "research_reports_page" $reportsOk ("count=" + (Get-RecordCount $reports.data))

  $savedReport = @($reports.data.records | Where-Object { $_.stockCode -eq "600519" } | Select-Object -First 1)
  if ($null -ne $savedReport -and $null -ne $savedReport.id) {
    $reportDetail = Invoke-RestMethod -Uri "$BackendBaseUrl/api/research/reports/$($savedReport.id)" -Headers @{ Authorization = "Bearer $token" }
    Add-Result $results "research_report_detail" ($reportDetail.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($reportDetail.data.report.summary)) "ok"
  }
  else {
    Add-Result $results "research_report_detail" $false "missing saved report id"
  }

  $normalUserDenied = $false
  try {
    Invoke-RestMethod -Uri "$BackendBaseUrl/api/admin/system/sync-status" -Headers @{ Authorization = "Bearer $token" } | Out-Null
  }
  catch {
    $normalUserDenied = $true
  }
  Add-Result $results "admin_sync_status_denies_normal_user" $normalUserDenied "expected admin-only access"

  $adminLoginBody = @{ username = $AdminUsername; password = $AdminPassword } | ConvertTo-Json
  $adminLogin = Invoke-RestMethod -Uri "$BackendBaseUrl/api/user/login" -Method Post -Headers $jsonHeaders -Body $adminLoginBody
  $adminToken = $adminLogin.data.token
  Add-Result $results "admin_login" ($adminLogin.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($adminToken)) ("user=" + $AdminUsername)

  $systemStatus = Invoke-RestMethod -Uri "$BackendBaseUrl/api/admin/system/sync-status" -Headers @{ Authorization = "Bearer $adminToken" }
  Add-Result $results "system_sync_status" ($systemStatus.code -eq 200 -and -not [string]::IsNullOrWhiteSpace($systemStatus.data.dataSource)) ("source=" + $systemStatus.data.dataSource)
}
catch {
  Add-Result $results "unexpected_exception" $false $_.Exception.Message
}

$results | Format-Table -AutoSize

if (($results | Where-Object { -not $_.Passed }).Count -gt 0) {
  exit 1
}
