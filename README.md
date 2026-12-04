# Cartify

Cartify is an e-commerce storefront with a Java 21 Spring Boot API and PostgreSQL. The browser UI is the original multipage HTML, CSS, and JavaScript. The Java application serves those files and the API from the same origin. The original Express and MongoDB code is in `backend/`.

## Run on Windows with Docker Desktop

Install Docker Desktop with Linux containers enabled. In PowerShell, clone the migration branch and open the project:

```powershell
git clone --branch spring-boot-migration https://github.com/thrinay296/cartify-ecommerce.git
cd cartify-ecommerce
Copy-Item .env.example .env
# Generate separate values and paste them into .env using a local editor.
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
[Convert]::ToBase64String([Security.Cryptography.RandomNumberGenerator]::GetBytes(32))
notepad .env
docker compose up --build -d
docker compose logs -f app
```

Use PowerShell 7 for the commands above. For Windows PowerShell 5.1, generate each value with `$bytes = New-Object byte[] 32; $rng = [Security.Cryptography.RandomNumberGenerator]::Create(); $rng.GetBytes($bytes); [Convert]::ToBase64String($bytes); $rng.Dispose()`.

Use one generated value for `POSTGRES_PASSWORD` and the other for `CARTIFY_JWT_SECRET`. Set an admin email and a unique password of at least 12 characters for first startup. Keep `.env` local and use a secure secret store when deploying. At startup, Spring runs Flyway migrations against PostgreSQL and Spring bootstraps the admin if configured. After the account is created, the two bootstrap variables can be cleared for subsequent starts.

- Storefront at [localhost:8080](http://localhost:8080/)
- Admin login at [localhost:8080/admin/login.html](http://localhost:8080/admin/login.html)
- Swagger UI at [localhost:8080/swagger-ui/index.html](http://localhost:8080/swagger-ui/index.html)
- API health at [localhost:8080/api/health](http://localhost:8080/api/health)

The catalog starts empty. Sign in as admin, create a category, then add a product with stock. Register a separate customer account to exercise checkout and returns. Stop the services with `docker compose down`. The named database volume persists between starts.

## Run directly with Java and PostgreSQL

Install JDK 21, Maven, and PostgreSQL. Create a database named `cartify` owned by a dedicated PostgreSQL login, or use the URL for another database owned by that login. Assign the environment variables below in your terminal and start the application. The app requires permission to create its first schema and run later Flyway migrations.

```powershell
$env:DATABASE_URL = 'jdbc:postgresql://localhost:5432/cartify'
$env:POSTGRES_USER = 'cartify'
# Set POSTGRES_PASSWORD and CARTIFY_JWT_SECRET in this shell from your local secret store.
# Optionally set CARTIFY_ADMIN_EMAIL and CARTIFY_ADMIN_PASSWORD for first startup.
mvn -f spring-backend/pom.xml spring-boot:run
```

To build and test, run `mvn -f spring-backend/pom.xml clean verify`. The integration suite uses Docker via Testcontainers. For a dedicated, disposable PostgreSQL database, set `CARTIFY_TEST_JDBC_URL`, `CARTIFY_TEST_DB_USER`, and `CARTIFY_TEST_DB_PASSWORD` to use it instead. To run the packaged application, use `java -jar spring-backend/target/cartify-1.0.0-SNAPSHOT.jar` with the same runtime variables.

| Variable | Purpose |
|---|---|
| `DATABASE_URL` | JDBC URL, defaults to `jdbc:postgresql://localhost:5432/cartify` |
| `POSTGRES_USER` | PostgreSQL login, defaults to `cartify` |
| `POSTGRES_PASSWORD` | Required PostgreSQL password |
| `CARTIFY_JWT_SECRET` | Required Base64-encoded secret containing at least 32 random bytes |
| `CARTIFY_ADMIN_EMAIL` and `CARTIFY_ADMIN_PASSWORD` | Optional first-start admin credentials, supplied together |
| `PORT` | Application HTTP port when running directly, defaults to `8080` |

PostgreSQL starts with a new schema. Use the [offline migration guide](docs/DATA_MIGRATION.md) to test an authorized export against a preview database. COD is available by default. Optional Razorpay test checkout needs `RAZORPAY_KEY_ID`, `RAZORPAY_KEY_SECRET` and `RAZORPAY_WEBHOOK_SECRET` together. See [payment flow](docs/PAYMENT_FLOW.md) for currency, capture, refunds and webhooks.

Open [readiness](http://localhost:8080/ready) to confirm the database connection. See the [Docker guide](docs/DOCKER_GUIDE.md), [security guide](docs/SECURITY_GUIDE.md), [CI guide](docs/CI_CD_GUIDE.md), [deployment guide](docs/DEPLOYMENT_GUIDE.md), and [project status](docs/PROJECT_STATUS.md).

See [architecture](docs/ARCHITECTURE.md), [database](docs/DATABASE.md), [API reference](docs/API_REFERENCE.md), [project flows](docs/PROJECT_FLOW.md), [Spring Boot concepts](docs/SPRING_BOOT_CONCEPTS.md), [interview questions](docs/INTERVIEW_QUESTIONS.md), [learning roadmap](docs/LEARNING_ROADMAP.md), and [test report](docs/TEST_REPORT.md).

## License

MIT. The original project is available for learning and portfolio use.
