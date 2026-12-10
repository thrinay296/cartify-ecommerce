# Architecture

## Source audit

The migration started from `main` at `8099cfa`. The existing Express app booted from `backend/server.js`, connected through `backend/config/db.js`, exposed eight route groups under `/api`, and used Mongoose models plus JWT and admin middleware. Its static storefront had no frontend build. `frontend/assets/js/api.js` selected a Render API or local Express, and `auth.js` and `cart.js` stored browser state locally. The checkout and admin workflows use HTML forms and JavaScript handlers. The README and original screenshots describe the storefront and admin dashboard.

| Express route group | Original behavior |
|---|---|
| auth | Registration, JWT login and current user |
| categories and products | Public catalog, filters and admin CRUD |
| cart | Authenticated replace, retrieve and clear; guest UI stored cart locally |
| orders | Checkout, price snapshots, history, admin status updates |
| coupons | Customer discount quote and admin CRUD |
| returns | Customer per-item request, admin review and status filter |
| reviews | Public product reviews, customer creation and owner/admin removal |
| health | JSON status |

The schemas and endpoint inventory are in [DATABASE.md](DATABASE.md) and [API_REFERENCE.md](API_REFERENCE.md).

## Runtime

```mermaid
flowchart LR
    Browser[Storefront and admin pages] -->|Same-origin HTTP| Spring[Spring Boot and Tomcat]
    Spring --> Static[Packaged frontend assets]
    Spring --> Security[Spring Security and JWT validation]
    Security --> MVC[REST controllers and validation]
    MVC --> Services[Business services and transaction boundaries]
    Services --> Repos[Spring Data repositories]
    Repos --> Hibernate[Hibernate ORM]
    Hibernate --> DB[(PostgreSQL)]
    Flyway[Flyway migrations] --> DB
    Swagger[Swagger UI] --> MVC
```

| Package | Responsibility |
|---|---|
| `controllers` | Routes, principals, request validation and method authorization |
| `services` | Account, catalog, coupon, cart, order and return rules |
| `repositories` | Spring Data JPA operations, filters and pessimistic locks |
| `entities` | Persistent relationships and timestamps |
| `dto` | Validated request records and JSON view conversion |
| `security` | JWT issuing, role helpers and JWT decoder |
| `configuration` | Security chain, OpenAPI and admin bootstrap |
| `exceptions` | HTTP error mapping |
| `utils` | String normalization and JSON map construction |

## Boundaries

The customer-facing catalog hides deactivated products. Historical order items hold snapshots, so removing a product from the catalog cannot break an old order. Checkout takes product locks in UUID order, calculates totals from the database, then takes a coupon lock if needed. The transaction covers stock changes, coupon redemption, purchase insertion, history and server cart clearing. Cancellation and return completion restore quantities under product locks. JWT validation reloads the account and uses its current database role.

Compose runs one app process and one PostgreSQL service in a private network. The built jar packages the storefront, so regular browser requests need no CORS configuration. The live database, persistent volume, secret management, TLS termination and monitoring remain deployment responsibilities.

## Phase 2 paths

```mermaid
flowchart LR
    Browser --> Checkout[OrderController and OrderService]
    Browser --> Pay[PaymentController and PaymentService]
    Pay --> Gateway[Razorpay test API]
    Gateway -->|Signed events| Pay
    Pay --> DB[(PostgreSQL purchases and event IDs)]
    Checkout --> DB
    Export[Offline MongoDB JSON] --> Import[Python importer]
    Import --> DB
    CI[GitHub Actions] --> Compose[Container readiness and persistence]
```

A consistent account lock allows checkout retries to reuse a persisted purchase. A purchase lock serializes gateway order creation, capture and refunds. The provider event marker and purchase update share a database transaction. The preview is independent of the original Node deployment. [Payment flow](PAYMENT_FLOW.md) · [Security](SECURITY_GUIDE.md) · [Deployment](DEPLOYMENT_GUIDE.md).
