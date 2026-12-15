# Graph Algorithm System - Backend

Hệ thống quản lý và xử lý đồ thị với các thuật toán chuẩn.

## 🚀 Tính năng

### Quản lý đồ thị
- ✅ Sinh đồ thị tự động (random)
- ✅ Tạo đồ thị thủ công
- ✅ Import/Export đồ thị (JSON, CSV)
- ✅ CRUD operations đầy đủ

### Thuật toán
- ✅ **Shortest Path**: Dijkstra, Bellman-Ford, A*
- ✅ **MST**: Kruskal, Prim
- ✅ **Max Clique**: Bron-Kerbosch
- ✅ **PageRank**: Tính độ quan trọng đỉnh
- ✅ So sánh hiệu năng các thuật toán

## 🛠️ Tech Stack

- **Java 17**
- **Spring Boot 3.2.1**
- **JGraphT 1.5.2** - Graph algorithms library
- **MySQL 8.0** - Database
- **Docker & Docker Compose**
- **Swagger/OpenAPI** - API documentation

## 📋 Prerequisites

- Java 17+
- Maven 3.9+
- MySQL 8.0+ (hoặc sử dụng Docker)
- Docker & Docker Compose (optional)

## 🔧 Cài đặt

### Option 1: Chạy với Docker (Recommended)

```bash
# Clone repository (--recurse-submodules để lấy plugin ponytail; đã clone rồi thì chạy: git submodule update --init)
git clone --recurse-submodules <repository-url>
cd graph-algorithm-system

# Build và chạy với docker-compose
docker-compose up -d

# Xem logs
docker-compose logs -f backend
```

Backend sẽ chạy tại: `http://localhost:8080`

### Option 2: Chạy local

1. **Cài đặt MySQL**

```bash
# Tạo database
mysql -u root -p
CREATE DATABASE graph_db;
CREATE USER 'graphuser'@'localhost' IDENTIFIED BY 'graphpass';
GRANT ALL PRIVILEGES ON graph_db.* TO 'graphuser'@'localhost';
FLUSH PRIVILEGES;
```

2. **Cấu hình application.properties**

Chỉnh sửa `src/main/resources/application.properties`:

```properties
spring.datasource.url=jdbc:mysql://localhost:3306/graph_db
spring.datasource.username=graphuser
spring.datasource.password=graphpass
```

3. **Build và chạy**

```bash
# Build project
mvn clean install

# Chạy application
mvn spring-boot:run

# Hoặc chạy jar file
java -jar target/graph-algorithm-system-1.0.0.jar
```

## 📚 API Documentation

Sau khi chạy application, truy cập Swagger UI:

```
http://localhost:8080/swagger-ui.html
```

### API Endpoints chính

#### Graph Management
```
POST   /api/graphs/generate      - Sinh đồ thị random
POST   /api/graphs/manual        - Tạo đồ thị thủ công
GET    /api/graphs               - Lấy danh sách đồ thị
GET    /api/graphs/{id}          - Lấy chi tiết đồ thị
PUT    /api/graphs/{id}          - Cập nhật đồ thị
DELETE /api/graphs/{id}          - Xóa đồ thị
```

#### Shortest Path Algorithms
```
POST   /api/algorithms/shortest-path/dijkstra     - Dijkstra
POST   /api/algorithms/shortest-path/bellman-ford - Bellman-Ford
POST   /api/algorithms/shortest-path/astar        - A*
POST   /api/algorithms/shortest-path/compare      - So sánh
```

#### MST Algorithms
```
POST   /api/algorithms/mst/kruskal  - Kruskal
POST   /api/algorithms/mst/prim     - Prim
POST   /api/algorithms/mst/compare  - So sánh
```

#### Other Algorithms
```
POST   /api/algorithms/clique/max           - Max Clique
POST   /api/algorithms/clique/all-maximal   - All Maximal Cliques
POST   /api/algorithms/pagerank             - PageRank
POST   /api/algorithms/pagerank/top         - Top Important Vertices
```

## 🧪 Ví dụ sử dụng

### 1. Sinh đồ thị random

```bash
curl -X POST http://localhost:8080/api/graphs/generate \
  -H "Content-Type: application/json" \
  -d '{
    "name": "Test Graph",
    "type": "UNDIRECTED",
    "vertexCount": 10,
    "edgeCount": 15,
    "weighted": true,
    "minWeight": 1.0,
    "maxWeight": 10.0,
    "connected": true
  }'
```

### 2. Tìm đường đi ngắn nhất (Dijkstra)

```bash
curl -X POST http://localhost:8080/api/algorithms/shortest-path/dijkstra \
  -H "Content-Type: application/json" \
  -d '{
    "graphId": 1,
    "sourceVertex": "A",
    "targetVertex": "F"
  }'
```

### 3. So sánh các thuật toán shortest path

```bash
curl -X POST http://localhost:8080/api/algorithms/shortest-path/compare \
  -H "Content-Type: application/json" \
  -d '{
    "graphId": 1,
    "sourceVertex": "A",
    "targetVertex": "F"
  }'
```

### 4. Tìm MST với Kruskal

```bash
curl -X POST http://localhost:8080/api/algorithms/mst/kruskal \
  -H "Content-Type: application/json" \
  -d '{
    "graphId": 1
  }'
```

### 5. Tính PageRank

```bash
curl -X POST http://localhost:8080/api/algorithms/pagerank \
  -H "Content-Type: application/json" \
  -d '{
    "graphId": 1,
    "parameters": {
      "dampingFactor": 0.85,
      "maxIterations": 100
    }
  }'
```

## 📊 Database Schema

```sql
-- Graphs table
CREATE TABLE graphs (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(255),
    type ENUM('DIRECTED', 'UNDIRECTED'),
    weighted BOOLEAN,
    vertex_count INT,
    edge_count INT,
    created_at TIMESTAMP
);

-- Vertices table
CREATE TABLE vertices (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    graph_id BIGINT,
    label VARCHAR(50),
    position_x DOUBLE,
    position_y DOUBLE,
    FOREIGN KEY (graph_id) REFERENCES graphs(id)
);

-- Edges table
CREATE TABLE edges (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    graph_id BIGINT,
    source_vertex_id BIGINT,
    target_vertex_id BIGINT,
    weight DOUBLE,
    FOREIGN KEY (graph_id) REFERENCES graphs(id)
);
```

## 🏗️ Project Structure

```
src/main/java/com/graphapp/
├── config/              # Configuration classes
│   ├── CorsConfig.java
│   └── OpenApiConfig.java
├── controller/          # REST Controllers
│   ├── GraphController.java
│   └── AlgorithmController.java
├── dto/                 # Data Transfer Objects
│   └── (Various DTOs)
├── model/              # Entity classes
│   ├── Graph.java
│   ├── Vertex.java
│   ├── Edge.java
│   └── AlgorithmExecution.java
├── repository/         # Data Access Layer
│   ├── GraphRepository.java
│   ├── VertexRepository.java
│   └── EdgeRepository.java
├── service/            # Business Logic
│   ├── GraphService.java
│   └── algorithm/
│       ├── ShortestPathService.java
│       ├── MSTService.java
│       ├── MaxCliqueService.java
│       └── PageRankService.java
├── util/               # Utility classes
│   ├── GraphGenerator.java
│   └── JGraphTConverter.java
└── GraphappApplication.java
```

## 🧪 Testing

```bash
# Run unit tests
mvn test

# Run integration tests
mvn verify

# Run specific test
mvn test -Dtest=GraphServiceTest
```

## 🐛 Troubleshooting

### MySQL Connection Issues

```bash
# Kiểm tra MySQL đang chạy
docker ps | grep mysql

# Xem logs MySQL
docker logs graph-mysql

# Restart MySQL container
docker-compose restart mysql
```

### Port Already in Use

```bash
# Kiểm tra process sử dụng port 8080
lsof -i :8080

# Kill process
kill -9 <PID>
```

## 📈 Performance

- Xử lý đồ thị lên đến **10,000 đỉnh**
- Response time < 2s cho đồ thị nhỏ (<100 đỉnh)
- Timeout 60s cho thuật toán phức tạp

## 🔒 Security

- CORS configuration
- Input validation
- SQL injection prevention (JPA)
- Error handling và logging

## 📝 TODO / Future Enhancements

- [ ] Authentication & Authorization
- [ ] Graph visualization endpoint
- [ ] Export to PNG/PDF
- [ ] Community Detection algorithm
- [ ] Network Flow algorithms
- [ ] Real-time collaboration
- [ ] Caching layer (Redis)
- [ ] Rate limiting

## 🤝 Contributing

1. Fork the project
2. Create feature branch (`git checkout -b feature/AmazingFeature`)
3. Commit changes (`git commit -m 'Add AmazingFeature'`)
4. Push to branch (`git push origin feature/AmazingFeature`)
5. Open Pull Request

## 📄 License

MIT License - xem file [LICENSE](LICENSE) để biết thêm chi tiết.

## 👥 Authors

- Your Name - Initial work

## 🙏 Acknowledgments

- JGraphT - Excellent graph algorithms library
- Spring Boot - Amazing framework
- MySQL - Reliable database