# Spring Boot concepts in Cartify

Paths below are package-relative under `spring-backend/src/main/java/com/cartify`.

| Concept | Where to read | How it works here |
|---|---|---|
| Boot and auto-configuration | `CartifyApplication.java`, `pom.xml` | Starts embedded Tomcat and configures MVC, JPA, Jackson and Flyway from starters and properties. |
| Configuration properties | `src/main/resources/application.properties` | Resolves environment values for ports, datasource and secret-backed settings. Hibernate validates Flyway's schema. |
| Component scanning | `CartifyApplication.java`, `services/OrderService.java` | The root application package contains controllers, services, components and configuration. |
| Constructor injection | `services/OrderService.java` | Dependencies are explicit and can be substituted in unit tests. |
| Java configuration and beans | `configuration/SecurityConfig.java` | Supplies BCrypt and configures the security filter chain. |
| REST and JSON binding | `controllers/OrderController.java`, `dto/Requests.java` | Spring MVC binds JSON to Java records and Jackson serializes browser-facing views. |
| Jakarta validation | `dto/Requests.java` | Nested `@Valid` constraints catch missing, null or invalid checkout lines and address fields. |
| Global controller advice | `exceptions/ApiErrors.java` | Maps domain, validation, security and integrity failures to status codes and a stable message field. |
| Entity lifecycle | `entities/BaseEntity.java` | JPA assigns UUIDs and sets timestamps during persist or update callbacks. |
| Modeling relationships | `entities/Purchase.java`, `entities/OrderItem.java` | The purchase cascades writes to children, and each item holds a product foreign key plus snapshot fields. |
| Embeddables and collection tables | `entities/Address.java`, `entities/Product.java` | Shipping values share the purchase row and ordered images use their own table. |
| JPA repositories | `repositories/PurchaseRepository.java` | Spring derives account history queries and executes explicit JPQL for locked reads. |
| Criteria, pagination and sorting | `services/CatalogService.java` | A specification combines filters. A pageable query limits data and provides counts. |
| Transaction proxies | `services/OrderService.java`, `services/CouponService.java` | Public service methods join the configured transaction; unchecked domain failures trigger rollback. |
| Dirty checking and flush | `services/CatalogService.java`, `services/OrderService.java` | Hibernate tracks changed managed fields. Flush sends SQL while commit ends the transaction. |
| Locking | `repositories/ProductRepository.java` | PostgreSQL row locks prevent two buyers from claiming the same inventory. |
| Stateless auth and bearer tokens | `configuration/SecurityConfig.java`, `security/JwtTokens.java` | Spring validates JWTs on each request; the role is loaded from the database. |
| Method security | `controllers/CouponController.java` | `@PreAuthorize` protects admin operations. Ownership checks live in services. |
| BCrypt | `services/AccountService.java` | Randomly salted password hashing and constant work for missing accounts help protect credentials. |
| Startup tasks | `configuration/AdminBootstrap.java` | An application runner creates the first admin from environment values. |
| OpenAPI | `configuration/OpenApiConfig.java` | springdoc exposes MVC route metadata and an HTTP bearer auth scheme. |
| Integration testing | `src/test/java/com/cartify/CartifyApiTest.java` | MockMvc goes through MVC and security while the application uses PostgreSQL and the real schema. |
| Unit testing | `src/test/java/com/cartify/services/CouponServiceTest.java` | Mockito stands in for the repository while JUnit checks coupon behavior. |

## Phase 2 concepts

| Concept | Where to read | Cartify behavior |
|---|---|---|
| JDBC and readiness | controllers/ReadinessController.java | A JdbcTemplate query checks the same datasource used by JPA. A database outage becomes a 503 readiness result. |
| Filter chain | security/SensitiveRateLimit.java | A OncePerRequestFilter checks bounded per-peer counters before authentication processing. |
| HMAC and raw bodies | security/PaymentSignature.java, controllers/PaymentController.java | Java Mac computes SHA-256 HMAC. The webhook reads bounded original bytes and compares the signature in constant time. |
| REST client and timeouts | services/RazorpayGateway.java | Spring RestClient sends an authenticated provider request using explicit connect and read deadlines. |
| Payment consistency | services/PaymentService.java, repositories/PurchaseRepository.java | A transactional service locks the purchase and validates provider facts. A unique event key makes re-delivery safe. |
| Idempotent checkout | services/OrderService.java, V2__payments.sql | An account lock and a composite uniqueness constraint ensure a repeated key cannot create a second order. |
| Transactional import | migration/import_cartify.py | Parameterized inserts into a Flyway-managed database use a single psycopg transaction. Dry run rolls it back. |
