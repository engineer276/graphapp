# Suggested Commands (verified)

## Backend (run from repo root)
- Build: `./mvnw clean install` (or `mvn clean install` if system Maven present).
- Run: `./mvnw spring-boot:run` (or `java -jar target/*.jar`).
- All tests: `./mvnw test`.
- Single test class: `./mvnw test -Dtest=<ClassName>` (e.g. `AlgorithmServiceImplTest`).
- Integration verify: `./mvnw verify`.
- Full stack (Docker): `run.sh` (Linux) / `run.bat` (Windows) → `docker-compose up -d --build`.
- Build sandbox images (required before user-code execution): `docker compose --profile sandbox build`.

## Frontend (run from `frontend/`)
- `npm install`
- `npm run dev` (port 3000)
- `npm run build` (Vite build), `npm run preview`
- `npm run lint`

## Windows shell notes
- Shell is PowerShell 5.1. Use `;` for sequential commands (no `&&`); `cmd1; if ($?) { cmd2 }` for dependent chaining.
- No `grep`/`ls`/`head` as unix; use `Select-String`, `Get-ChildItem`, `Select-Object -First N`.
- Paths with spaces must be quoted.
- Maven wrapper is `mvnw.cmd` (not `./mvnw`) in PowerShell; both work.
