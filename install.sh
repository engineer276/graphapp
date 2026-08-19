#!/bin/bash
set -euo pipefail

GREEN='\033[0;32m'
YELLOW='\033[1;33m'
RED='\033[0;31m'
NC='\033[0m'

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Graph Algorithm System - Full Installer${NC}"
echo -e "${GREEN}========================================${NC}"

# --- Prerequisite: Docker ---
if ! command -v docker &> /dev/null; then
    echo -e "${RED}[ERROR] Docker is not installed. Install it first: https://docs.docker.com/engine/install/${NC}"
    exit 1
fi

# --- Detect compose (v2 plugin or v1 standalone) ---
COMPOSE="docker compose"
if ! docker compose version &> /dev/null; then
    if command -v docker-compose &> /dev/null; then
        COMPOSE="docker-compose"
    else
        echo -e "${RED}[ERROR] Docker Compose is not available. Install it or enable the compose plugin.${NC}"
        exit 1
    fi
fi

echo -e "${YELLOW}[1/4] Building application images (backend + frontend + sandboxes)...${NC}"
$COMPOSE --profile sandbox build

echo -e "${YELLOW}[2/4] Starting services...${NC}"
# First boot: seed admin account + builtin algorithms into the empty MySQL volume.
APP_SEED_DATA_ENABLED=true $COMPOSE up -d

echo -e "${YELLOW}[3/4] Waiting for backend to become healthy...${NC}"
READY=0
for i in $(seq 1 60); do
    if docker exec graph-backend sh -c "wget -q --spider http://localhost:8080/api-docs" 2>/dev/null; then
        READY=1
        break
    fi
    sleep 2
done

if [ "$READY" = "1" ]; then
    echo -e "${GREEN}Backend is up.${NC}"
else
    echo -e "${RED}[WARN] Backend did not respond within 2 minutes.${NC}"
    echo "Showing last 50 log lines - check the error below:"
    $COMPOSE logs --tail 50 backend
    exit 1
fi

echo -e "${GREEN}[4/4] Done${NC}"
echo ""
echo -e "  Frontend:   ${YELLOW}http://localhost${NC}"
echo -e "  Backend:    ${YELLOW}http://localhost:8080${NC}"
echo -e "  Swagger UI: ${YELLOW}http://localhost:8080/swagger-ui.html${NC}"
echo ""
echo -e "  Default admin account (seeded on first boot):"
echo -e "    email:    admin@graphapp.com"
echo -e "    password: Admin@123"
echo ""
echo -e "  Sandbox images for user-submitted code execution were built."
