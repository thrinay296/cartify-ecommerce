# Cartify interview questions

## 1. What changed during the migration?

Spring Boot and PostgreSQL replaced Express and MongoDB for the new runtime. The original pages, styles and browser JavaScript supplied the UI.

## 2. Why keep a modular monolith?

Checkout, coupons and stock share a relational transaction. One deployable keeps that boundary simple for this project.

## 3. How does the browser reach the API?

The packaged jar serves the HTML and scripts, and api.js uses the same-origin /api prefix.

## 4. What enables component scanning?

CartifyApplication uses @SpringBootApplication in com.cartify, above the application packages.

## 5. Why inject constructor parameters?

Required collaborators are visible and immutable, and unit tests can substitute them.

## 6. What belongs in controllers?

HTTP routing, principal extraction, validation and authorization annotations. Services enforce workflow rules.

## 7. What does JpaRepository provide?

CRUD and persistence operations for a typed entity and UUID key. Repositories add derived queries and explicit JPQL.

## 8. Why use a request DTO?

Requests.java defines writable fields and validation. A JSON role, stock log or rating counter cannot be mass-assigned onto an entity.

## 9. How does Hibernate create identifiers?

BaseEntity uses GenerationType.UUID. PostgreSQL stores them with the native uuid type.

## 10. What problem does Flyway solve?

It applies an ordered, versioned schema and records the history. Hibernate validates mappings against that schema.

## 11. What are the main normalized aggregates?

Catalog products, accounts, carts, purchases, coupons, returns and reviews have distinct tables and explicit relationships.

## 12. Why keep product snapshots in order items?

Historical prices, names and images must survive future catalog edits.

## 13. Why is the shipping address embedded?

An address is a value belonging to one purchase. It maps to columns on that purchase's row.

## 14. How are product images ordered?

A collection table stores product_id, position and image using @ElementCollection and @OrderColumn.

## 15. How are automatic timestamps populated?

JPA invokes BaseEntity's persist and update callbacks.

## 16. Which rows support a customer order history?

Purchases hold the account foreign key and timestamps, and an account-plus-created-time index supports the query.

## 17. Why choose BigDecimal?

Decimal money arithmetic avoids binary floating-point errors and matches PostgreSQL numeric columns.

## 18. How are percent discounts rounded?

CouponService caps the discount at the subtotal and rounds the result to cents using HALF_UP.

## 19. Why is the quote subtotal client-supplied?

The quote is an estimate. Checkout computes a fresh subtotal from product rows before redeeming the coupon.

## 20. How does checkout prevent negative stock?

It locks products, checks requested quantities against current stock, and uses a SQL nonnegative constraint as a second boundary.

## 21. Why lock products in UUID order?

A consistent acquisition order reduces deadlocks when concurrent orders contain overlapping products.

## 22. What covers the checkout transaction?

Purchase placement, stock logs and updates, coupon redemption, order history and server-cart clearing.

## 23. What happens if a coupon fails during checkout?

A domain exception aborts the transaction, so already-written stock changes and logs roll back.

## 24. Does flush commit changes?

Flush sends SQL to PostgreSQL. The surrounding transaction determines whether the effects commit or roll back.

## 25. What does dirty checking do here?

It detects changes to loaded products, coupons and orders and writes those changes on flush.

## 26. How does the integration test verify overselling prevention?

Two customers concurrently request the single available item. The test expects one 201 response, one 409 and consistent stock.

## 27. What stops duplicate return requests?

A unique foreign key on return_requests.order_item_id enforces one request per purchased line.

## 28. How does a return verify ownership?

ReturnService loads the purchase, compares its account with the principal, and looks up the item in that purchase.

## 29. When is returned stock restored?

When the return moves from approved to refunded. Replaying the current status leaves stock unchanged.

## 30. Is card or UPI payment collected?

The app records the requested method with a pending state. A live provider integration is outside this implementation.

## 31. What controls order statuses?

OrderService defines allowable transitions. Only admins can call the status endpoint, and the service records a history row.

## 32. Can customers see another customer's order?

OrderService checks account ownership and permits administrators to access individual orders.

## 33. What does the JWT contain?

It has the account UUID as subject, issuer cartify, issued-at time and a two-hour expiry.

## 34. What role information is trusted?

Spring loads the current role from PostgreSQL after validating the token. The UI role only controls display.

## 35. Why can JWT verification fail?

An invalid signature, expired token, incorrect issuer or missing account causes authentication to fail.

## 36. How do password hashes differ from JWT signatures?

BCrypt compares a supplied password with a salted stored hash. JWT HMAC validates token integrity using a server secret.

## 37. How is the initial admin created?

AdminBootstrap uses optional environment variables and delegates to AccountService. An email already registered as customer is never promoted by startup.

## 38. Why compare against a dummy password hash?

Login does BCrypt work for unknown emails too, reducing timing differences between unknown-user and wrong-password failures.

## 39. Why configure stateless sessions?

Every API request authenticates through a bearer header. The service does not persist a server-side browser login session.

## 40. Where are browser sessions stored?

auth.js stores the token and account view in local storage. These keys are separate from the legacy deployment's keys.

## 41. Why escape rendered values?

Some templates use innerHTML. Escaping untrusted text and validating image URLs preserves document structure.

## 42. Which filters are implemented?

The catalog supports category, featured status, substring search, min/max price and sorting with pages.

## 43. Why add an ID sort tie-breaker?

Products with equal prices or ratings receive a deterministic relative order across pages.

## 44. How does review aggregation stay consistent?

Review changes take a product lock and recalculate the count and average before commit.

## 45. Why deactivate a product?

Keeping its row preserves order references. Public catalog queries hide the inactive item.

## 46. Why can deletion of a category return 409?

A product can still reference the category, and PostgreSQL rejects deleting the referenced row.

## 47. How is stale cart pricing handled?

Checkout uses current product prices, even if the browser cart still displays an earlier price.

## 48. How do guest and authenticated carts differ?

The storefront keeps guest lines locally. The Cart API provides authenticated replacement, retrieval and clearing in PostgreSQL.

## 49. What does @Valid do on nested shipping data?

It cascades into the Shipping record so missing required fields cause a 400 response before checkout begins.

## 50. How does global error handling help the UI?

API errors expose a stable message field, so apiFetch can throw one useful Error for form handlers.

## 51. What is a 401 versus a 403 in Cartify?

A 401 means authentication failed or is required. A 403 means the authenticated account lacks permission.

## 52. What does Swagger enable here?

It documents routes and request schemas and lets a learner supply a bearer token for interactive calls.

## 53. Why mock CouponRepository in the unit tests?

The tests focus on normalization, rounding, expiry and usage without a database or web container.

## 54. Why run integration tests against PostgreSQL?

They exercise Flyway types and constraints, Spring security and transactional behavior on the target engine.

## 55. What would importing MongoDB records require?

Export collections, map each ObjectId to a stable UUID, insert parent rows before dependents, and reconcile legacy data conflicts.

## 56. Where should production credentials be stored?

Inject them from environment or a managed secret store. The tracked .env.example only names the variables.
