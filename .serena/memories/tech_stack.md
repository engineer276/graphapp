# Tech Stack (version pins matter)

## Backend
- Java 17, Spring Boot 3.2.1 (parent POM). Maven (wrapper `mvnw`/`mvnw.cmd` present).
- JGraphT 1.5.2 (core + ext) — graph algorithms.
- MySQL 8.0 (Connector/J, runtime). JPA via `spring-boot-starter-data-jpa`, `ddl-auto=update`.
- Security: `spring-boot-starter-security` + jjwt 0.12.5 (api/impl/jackson).
- Lombok 1.18.46 (annotationProcessorPath configured; `optional` dep, excluded from boot jar).
- Swagger/OpenAPI: `springdoc-openapi-starter-webmvc-ui` 2.3.0.
- CSV: opencsv 5.9. JSON: jackson-databind.
- Test: `spring-boot-starter-test`, mockito 5.11.0 (core + junit-jupiter).

## Frontend (`frontend/`)
- React 18.2, Vite 5.0.8, `@vitejs/plugin-react` 4.2.1.
- Tailwind 3.3.6 + postcss 8.4 + autoprefixer 10.4.
- State: zustand 4.4.7. Routing: react-router-dom 6.20.
- Viz: cytoscape 3.34, react-cytoscapejs 2.0, d3 7.8. Charts: recharts 2.10.
- Editor: @monaco-editor/react 4.6, react-simple-code-editor 0.14, prismjs 1.30.
- ESLint 8.55 (flat config), react/react-hooks/react-refresh plugins.

## Infra
- Docker + docker-compose. Backend container + MySQL + code-sandbox; per-language sandbox images in `docker/sandbox/` (profile `sandbox`).
