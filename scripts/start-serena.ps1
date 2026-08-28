$ProjectPath = "D:\graphappbackup\graphapp"
$Port = 9121
$PidFile = "$ProjectPath\.serena\serena.pid"

$portInUse = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
if ($portInUse) {
    Write-Host "Serena đã đang chạy trên port $Port. Không khởi động lại." -ForegroundColor Yellow
    exit 0
}

Write-Host "Đang khởi động Serena MCP server (SSE, port $Port)..." -ForegroundColor Cyan

$process = Start-Process -FilePath "uvx" `
    -ArgumentList "--from", "git+https://github.com/oraios/serena", "serena", "start-mcp-server", `
                  "--context", "desktop-app", "--project", $ProjectPath, `
                  "--transport", "streamable-http", "--port", $Port `
    -WorkingDirectory $ProjectPath `
    -WindowStyle Hidden `
    -PassThru `
    -RedirectStandardOutput "$ProjectPath\.serena\serena-stdout.log" `
    -RedirectStandardError "$ProjectPath\.serena\serena-stderr.log"

New-Item -ItemType Directory -Force -Path "$ProjectPath\.serena" | Out-Null
$process.Id | Out-File -FilePath $PidFile -Encoding ascii

Write-Host "Đã khởi động (PID: $($process.Id)). Đang chờ server sẵn sàng..." -ForegroundColor Cyan

$maxWait = 60
$waited = 0
while ($waited -lt $maxWait) {
    $ready = Get-NetTCPConnection -LocalPort $Port -State Listen -ErrorAction SilentlyContinue
    if ($ready) {
        Write-Host "Serena đã sẵn sàng tại http://127.0.0.1:$Port/sse" -ForegroundColor Green
        Write-Host "Dashboard: http://127.0.0.1:24282/dashboard/index.html" -ForegroundColor Gray
        exit 0
    }
    Start-Sleep -Seconds 2
    $waited += 2
    Write-Host "... đang chờ ($waited s)" -ForegroundColor DarkGray
}

Write-Host "Quá thời gian chờ. Kiểm tra log tại $ProjectPath\.serena\serena-stderr.log" -ForegroundColor Red
