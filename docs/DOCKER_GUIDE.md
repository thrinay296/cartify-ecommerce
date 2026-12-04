# Docker guide

On Windows, check virtualization, open an elevated terminal, run `wsl --install` and restart if prompted. Install Docker Desktop, enable the WSL 2 engine and Linux containers, then verify `docker version` and `docker compose version` in a regular PowerShell window. Follow the [official Windows installation guide](https://docs.docker.com/desktop/setup/install/windows-install/).

From the migration branch, create `.env` using the README instructions. Then run:

```powershell
docker compose config --quiet
docker compose up --build --wait --wait-timeout 150
Invoke-RestMethod http://localhost:8080/ready
docker compose ps
docker compose logs --tail 100 app
docker compose down
```

The Maven stage packages Java plus the original storefront. The JRE stage runs the jar as a non-root user. The database starts first and its `pg_isready` check gates the app. Flyway applies the migrations and Hibernate validates them. `ReadinessController` checks a real database connection through JdbcTemplate and returns 503 if it cannot query. Runtime app credentials are inherited from the shell or Compose .env.

The `cartify_data` named volume survives normal `docker compose down`. Back up before intentional removal. The CI workflow verifies persistence by writing a disposable marker before stopping and reading it after restarting. PostgreSQL's port remains internal to Compose.

**Interview question.** How is readiness different from liveness? A process can be alive and unable to serve orders. Readiness checks a database connection, which is required to serve traffic.

Local Docker execution is blocked in the current Windows environment because Docker Desktop and the WSL Linux subsystem are missing. Check the latest [test report](TEST_REPORT.md) for CI results.
