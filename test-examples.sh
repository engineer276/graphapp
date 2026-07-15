#!/bin/bash

# API Testing Examples for Graph Algorithm System

BASE_URL="http://localhost:8080/api"

echo "========================================="
echo "Graph Algorithm System - API Test Examples"
echo "========================================="
echo ""

# Colors
GREEN='\033[0;32m'
YELLOW='\033[1;33m'
NC='\033[0m'

# 1. Generate a random graph
echo -e "${GREEN}1. Generating random graph...${NC}"
GRAPH_RESPONSE=$(curl -s -X POST $BASE_URL/graphs/generate \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Graph",
    "type": "UNDIRECTED",
    "vertexCount": 8,
    "edgeCount": 12,
    "weighted": true,
    "minWeight": 1.0,
    "maxWeight": 10.0,
    "connected": true
  }')

GRAPH_ID=$(echo $GRAPH_RESPONSE | grep -o '"id":[0-9]*' | grep -o '[0-9]*')
echo -e "${YELLOW}Created graph with ID: $GRAPH_ID${NC}"
echo $GRAPH_RESPONSE | jq '.'
echo ""

sleep 1

# 2. Get all graphs
echo -e "${GREEN}2. Getting all graphs...${NC}"
curl -s -X GET $BASE_URL/graphs | jq '.'
echo ""

sleep 1

# 3. Run Dijkstra algorithm
echo -e "${GREEN}3. Running Dijkstra algorithm...${NC}"
curl -s -X POST $BASE_URL/algorithms/shortest-path/dijkstra \
  -H "Content-Type: application/json" \
  -d "{
    \"graphId\": $GRAPH_ID,
    \"sourceVertex\": \"A\",
    \"targetVertex\": \"H\"
  }" | jq '.'
echo ""

sleep 1

# 4. Compare shortest path algorithms
echo -e "${GREEN}4. Comparing all shortest path algorithms...${NC}"
curl -s -X POST $BASE_URL/algorithms/shortest-path/compare \
  -H "Content-Type: application/json" \
  -d "{
    \"graphId\": $GRAPH_ID,
    \"sourceVertex\": \"A\",
    \"targetVertex\": \"H\"
  }" | jq '.'
echo ""

sleep 1

# 5. Run Kruskal MST
echo -e "${GREEN}5. Running Kruskal MST algorithm...${NC}"
curl -s -X POST $BASE_URL/algorithms/mst/kruskal \
  -H "Content-Type: application/json" \
  -d "{
    \"graphId\": $GRAPH_ID
  }" | jq '.'
echo ""

sleep 1

# 6. Compare MST algorithms
echo -e "${GREEN}6. Comparing MST algorithms...${NC}"
curl -s -X POST $BASE_URL/algorithms/mst/compare \
  -H "Content-Type: application/json" \
  -d "{
    \"graphId\": $GRAPH_ID
  }" | jq '.'
echo ""

sleep 1

# 7. Find max clique
echo -e "${GREEN}7. Finding maximum clique...${NC}"
curl -s -X POST $BASE_URL/algorithms/clique/max \
  -H "Content-Type: application/json" \
  -d "{
    \"graphId\": $GRAPH_ID
  }" | jq '.'
echo ""

sleep 1

# 8. Calculate PageRank
echo -e "${GREEN}8. Calculating PageRank...${NC}"
curl -s -X POST $BASE_URL/algorithms/pagerank \
  -H "Content-Type: application/json" \
  -d "{
    \"graphId\": $GRAPH_ID,
    \"parameters\": {
      \"dampingFactor\": 0.85,
      \"maxIterations\": 100
    }
  }" | jq '.'
echo ""

sleep 1

# 9. Export to JSON
echo -e "${GREEN}9. Exporting graph to JSON...${NC}"
curl -s -X GET "$BASE_URL/export/$GRAPH_ID/json" | jq '.'
echo ""

sleep 1

# 10. Export to CSV Edge List
echo -e "${GREEN}10. Exporting graph to CSV (edge list)...${NC}"
curl -s -X GET "$BASE_URL/export/$GRAPH_ID/csv/edgelist"
echo ""

echo "========================================="
echo "All tests completed!"
echo "========================================="