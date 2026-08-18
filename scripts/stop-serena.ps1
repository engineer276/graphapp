$ProjectPath = "D:\graphappbackup\graphapp"
$PidFile = "$ProjectPath\.serena\serena.pid"

if (Test-Path $PidFile) {
    $processId = Get-Content $PidFile
    $proc = Get-Process -Id $processId -ErrorAction SilentlyContinue
    if ($proc) {
        Stop-Process -Id $processId -Force
        Write-Host "Đã dừng Serena (PID: $processId)." -ForegroundColor Green
    } else {
        Write-Host "Không tìm thấy tiến trình đang chạy (có thể đã tắt sẵn)." -ForegroundColor Yellow
    }
    Remove-Item $PidFile -Force
} else {
    Write-Host "Không tìm thấy file PID — Serena có thể chưa từng được khởi động bằng script này." -ForegroundColor Yellow
}
