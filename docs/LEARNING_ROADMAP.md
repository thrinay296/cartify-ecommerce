# Seven-day learning roadmap

| Day | Read and run | Check your understanding |
|---|---|---|
| 1 | Run Cartify, inspect the request in browser DevTools, and map files using ARCHITECTURE. | Trace where the browser gets HTML and where it gets product JSON. |
| 2 | Read Flyway V1, BaseEntity, Purchase and OrderItem. Inspect tables with psql. | Explain foreign keys, snapshots and what an embeddable maps to. |
| 3 | Trace registration and login across AuthController, AccountService and JwtTokens. Try an expired or missing token. | Explain hashing, signature validation, role checks and why a customer cannot assign a role. |
| 4 | Create products and trace CatalogService filters with Swagger. Add and remove a review. | Explain specifications, deterministic pagination and rating recalculation. |
| 5 | Read OrderService and the rollback/concurrency tests. Place a discounted order, cancel another and compare stock logs. | Explain what runs in the same transaction, the locks taken and rollback behavior. |
| 6 | Deliver an order, submit a return, approve it and record completion. Read ApiErrors, Requests and Test Report. | Walk through a denied request and identify the layer that stops it. |
| 7 | Run the test suite and rehearse questions from INTERVIEW_QUESTIONS. Draw the architecture from memory. | Deliver a two-minute project overview, then explain one tradeoff and one bug the concurrency test prevents. |
