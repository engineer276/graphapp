@echo off
echo Starting Graph Algorithm System...
docker-compose down
docker-compose up -d --build
echo Waiting for services...
timeout /t 15
echo Backend: http://localhost:8080
echo Swagger: http://localhost:8080/swagger-ui.html
pause