#!/bin/bash

# Colors for output
RED='\033[0;31m'
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m' # No Color

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}Graph Algorithm System - Quick Start${NC}"
echo -e "${GREEN}========================================${NC}"

# Check if Docker is installed
if ! command -v docker &> /dev/null; then
    echo -e "${RED}Error: Docker is not installed${NC}"
    exit 1
fi

# Check if Docker Compose is installed
if ! command -v docker-compose &> /dev/null; then
    echo -e "${RED}Error: Docker Compose is not installed${NC}"
    exit 1
fi

echo -e "${YELLOW}Stopping existing containers...${NC}"
docker-compose down

echo -e "${YELLOW}Building and starting containers...${NC}"
docker-compose up -d --build

echo -e "${YELLOW}Waiting for services to be ready...${NC}"
sleep 10

# Check if MySQL is ready
echo -e "${YELLOW}Checking MySQL status...${NC}"
until docker exec graph-mysql mysqladmin ping -h localhost --silent; do
    echo -e "${YELLOW}Waiting for MySQL...${NC}"
    sleep 2
done
echo -e "${GREEN}✓ MySQL is ready${NC}"

# Check if Backend is ready
echo -e "${YELLOW}Checking Backend status...${NC}"
for i in {1..30}; do
    if curl -s http://localhost:8080/api/graphs > /dev/null; then
        echo -e "${GREEN}✓ Backend is ready${NC}"
        break
    fi
    if [ $i -eq 30 ]; then
        echo -e "${RED}Error: Backend failed to start${NC}"
        docker-compose logs backend
        exit 1
    fi
    sleep 2
done

echo -e "${GREEN}========================================${NC}"
echo -e "${GREEN}System is ready!${NC}"
echo -e "${GREEN}========================================${NC}"
echo ""
echo -e "Backend API: ${YELLOW}http://localhost:8080${NC}"
echo -e "Swagger UI:  ${YELLOW}http://localhost:8080/swagger-ui.html${NC}"
echo -e "API Docs:    ${YELLOW}http://localhost:8080/api-docs${NC}"
echo ""
echo -e "To view logs: ${YELLOW}docker-compose logs -f${NC}"
echo -e "To stop:      ${YELLOW}docker-compose down${NC}"
echo ""