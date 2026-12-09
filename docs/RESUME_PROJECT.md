# Cartify resume and interview notes

**Cartify | Java Full-Stack E-commerce Storefront**

Java 21, Spring Boot, Spring Security, JWT, Spring Data JPA, PostgreSQL, Flyway, Maven, Docker, GitHub Actions, HTML, CSS and vanilla JavaScript.

[Java source branch](https://github.com/thrinay296/cartify-ecommerce/tree/cartify-java-portfolio) · [Live preview](https://cartify-spring-preview.onrender.com/) · [CI evidence](https://github.com/thrinay296/cartify-ecommerce/actions/runs/48278378338)

## Resume bullets

- Migrated an e-commerce backend to Java 21 and Spring Boot, delivering REST APIs for catalog, cart, checkout and order administration backed by PostgreSQL and Flyway.
- Applied Spring Security, JWT authentication and resource ownership checks to protect customer orders and role-restricted administration endpoints.
- Protected inventory with transactional PostgreSQL row locks, then validated concurrent checkout, rollback and cancellation retries using integration tests and GitHub Actions.

## 30-second introduction

Cartify is a Java 21 and Spring Boot storefront with a vanilla JavaScript frontend and PostgreSQL. It covers product discovery, cart, checkout and order management. The backend calculates prices and locks inventory during checkout. I can demonstrate the COD workflow on the Render preview and show the PostgreSQL tests that exercise concurrent purchases and cancellation.

## 60-second explanation

Spring Boot serves both the storefront and the REST API. Spring Security authenticates requests with JWTs, and the service layer checks whether a customer owns the order they are requesting. PostgreSQL stores products, orders, inventory and stock adjustments, with Flyway managing schema changes. Checkout checks stock while holding product row locks, calculates totals from stored prices and saves the order in one transaction. When two buyers request the last unit, one succeeds and the other receives a conflict. Cancellation locks the order before restoring stock so that another cancellation request cannot apply a second stock adjustment. GitHub Actions verifies the Maven build, database importer and Docker Compose startup.

## Two-minute technical explanation

Start with the business problem: a customer needs a reliable shopping and checkout flow while an admin handles products, stock, fulfillment and returns. The browser uses same-origin JSON requests. Spring MVC maps routes to controllers, DTO validation checks request values, services apply business rules and repositories access PostgreSQL through JPA.

Follow one checkout request through OrderController.place and OrderService.place. The service locks the buyer account before looking up the idempotency key. It obtains product locks in consistent order, then prices each order line using the current database record. Each stock adjustment and the final order write belong to the same database transaction. If a later validation or database write fails, the stock changes and order are rolled back. For two concurrent buyers, one transaction waits on the shared product row and checks the committed stock before deciding whether to proceed. The integration suite covers a last-item race and baskets that share products but supply them in reverse order.

For cancellation, OrderService.cancel locks the purchase and checks ownership, payment method and order status. The shared transition records the change and restores inventory in the same transaction. Repeating the request sees the cancelled purchase and returns its current state. Spring Security protects admin-only routes while service-level ownership checks cover individual resources. The Render preview demonstrates COD, and CI tests the Docker build and database persistence under Compose.

## Points to defend

- Walk through one accepted checkout and one rejected checkout using the actual PostgreSQL integration tests.
- Explain how stable lock ordering reduces deadlocks and how the nonnegative stock constraint protects the database.
- Describe what an idempotency key covers and why an order lock prevents duplicate cancellation side effects.
- Distinguish the mocked Razorpay provider tests from the hosted payment verification still requiring test credentials.
- Explain the limitations of free hosting and label any future features as proposed.

Continue with the [learning roadmap](LEARNING_ROADMAP.md) and [project interview questions](INTERVIEW_QUESTIONS.md).
