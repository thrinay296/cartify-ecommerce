# Seven-day learning roadmap

| Day | Read and run | Check your understanding |
|---|---|---|
| 1 | Run Cartify, inspect the request in browser DevTools, inspect /ready and map Docker services using ARCHITECTURE and DOCKER_GUIDE. | Trace where the browser gets HTML and where it gets product JSON. |
| 2 | Read Flyway V1, BaseEntity, Purchase and OrderItem. Inspect tables with psql and dry-run the synthetic migration checks. | Explain foreign keys, snapshots and what an embeddable maps to. |
| 3 | Trace registration and login across AuthController, AccountService and JwtTokens. Try a missing token and trace the auth limiter. | Explain hashing, signature validation, role checks and why a customer cannot assign a role. |
| 4 | Create products and trace CatalogService filters with Swagger. Add a review and compare page boundaries, sorting and filters. | Explain specifications, deterministic pagination and rating recalculation. |
| 5 | Read OrderService and the rollback/concurrency tests. Place COD and trace a mocked Razorpay payment, signature and replay. | Explain what runs in the same transaction, the locks taken and rollback behavior. |
| 6 | Deliver an order, submit a return, approve it and record completion. Read the refund state machine, ApiErrors and test report. | Walk through a denied request and identify the layer that stops it. |
| 7 | Read CI and deployment guides, run the tests and rehearse interview questions. Draw the architecture from memory. | Deliver a two-minute project overview, then explain one tradeoff and one bug the concurrency test prevents. |
