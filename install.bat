@echo off
setlocal
chcp 65001 >nul
echo ========================================
echo  Graph Algorithm System - Full Installer
echo ========================================

rem --- Prerequisite: Docker ---
where docker >nul 2>nul
if errorlevel 1 (
    echo [ERROR] Docker is not installed.
    echo Install Docker Desktop first: https://www.docker.com/products/docker-desktop/
    echo Then run this script again.
    pause
    exit /b 1
)

rem --- Detect compose (v2 plugin or v1 standalone) ---
set "COMPOSE=docker compose"
docker compose version >nul 2>nul
if errorlevel 1 (
    where docker-compose >nul 2>nul
    if errorlevel 1 (
        echo [ERROR] Docker Compose is not available. Install it or enable the compose plugin.
        pause
        exit /b 1
    )
    set "COMPOSE=docker-compose"
)

echo [1/4] Building application images (backend + frontend + sandboxes)...
%COMPOSE% --profile sandbox build
if errorlevel 1 (
    echo [ERROR] Image build failed. See output above.
    pause
    exit /b 1
)

echo [2/4] Starting services...
rem First boot: seed admin account + builtin algorithms into the empty MySQL volume.
set "APP_SEED_DATA_ENABLED=true"
%COMPOSE% up -d
if errorlevel 1 (
    echo [ERROR] Container startup failed. See output above.
    pause
    exit /b 1
)

echo [3/4] Waiting for backend to become healthy...
set "READY=0"
for /L %%i in (1,1,60) do (
    ping -n 2 127.0.0.1 >nul
    docker exec graph-backend sh -c "wget -q --spider http://localhost:8080/api-docs" >nul 2>nul
    if not errorlevel 1 (
        set "READY=1"
        goto :ready
    )
)
:ready
if "%READY%"=="1" (
    echo Backend is up.
) else (
    echo [WARN] Backend did not respond within 2 minutes.
    echo Showing last 50 log lines - check the error below:
    %COMPOSE% logs --tail 50 backend
    pause
    exit /b 1
)

echo [4/4] Done.
echo.
echo   Frontend:   http://localhost
echo   Backend:    http://localhost:8080
echo   Swagger UI: http://localhost:8080/swagger-ui.html
echo.
echo   Default admin account (seeded on first boot):
echo     email:    admin@graphapp.com
echo     password: Admin@123
echo.
echo   Sandbox images for user-submitted code execution were built.
pause
