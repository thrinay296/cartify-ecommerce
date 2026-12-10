# Database

Flyway's [V1 migration](../spring-backend/src/main/resources/db/migration/V1__cartify.sql) defines the PostgreSQL schema and Hibernate validates the mappings at startup. IDs are UUIDs and timestamps use `timestamptz`. Currency amounts use `numeric` with two fractional digits and Java `BigDecimal`.

[V3](../spring-backend/src/main/resources/db/migration/V3__saved_addresses.sql) adds customer-owned addresses. The account foreign key controls ownership and cleans up saved addresses if an account is deleted. Each purchase still stores its own shipping snapshot. [V4](../spring-backend/src/main/resources/db/migration/V4__unstarted_reservations.sql) indexes unpaid online orders that have no provider reference, so the expiry job can find old reservations in batches.

## Source mapping

| Mongoose model and nested fields | PostgreSQL destination |
|---|---|
| User, role, embedded addresses | `accounts` stores identity, BCrypt hash and role. Saved profile addresses had no endpoint. Checkout addresses live on the order. |
| Category, name and slug | `categories`, with unique name and slug |
| Product, images, stock logs, review counters | `products`, ordered `product_images`, and `stock_logs` |
| Cart, embedded items and product summaries | `cart_items`, one row per account and product. Current catalog fields populate the response. |
| Order, embedded item snapshots, address, status history, payment and coupon | `purchases`, `order_items`, `order_statuses`. Shipping columns, coupon snapshot and requested payment method live on `purchases`. |
| Coupon, type, limit and usage | `coupons`, unique normalized code |
| Return, order item, customer and status | `return_requests`, one per order item. Owner and order are derived through that item. |
| Review, product, customer and rating | `reviews`, unique product and account pair |

```mermaid
erDiagram
    CATEGORIES ||--o{ PRODUCTS : categorizes
    PRODUCTS ||--o{ PRODUCT_IMAGES : displays
    PRODUCTS ||--o{ STOCK_LOGS : records
    ACCOUNTS ||--o{ CART_ITEMS : owns
    PRODUCTS ||--o{ CART_ITEMS : references
    ACCOUNTS ||--o{ PURCHASES : places
    PURCHASES ||--|{ ORDER_ITEMS : contains
    PRODUCTS ||--o{ ORDER_ITEMS : snapshots
    PURCHASES ||--|{ ORDER_STATUSES : records
    ORDER_ITEMS ||--o| RETURN_REQUESTS : may_request
    ACCOUNTS ||--o{ REVIEWS : writes
    PRODUCTS ||--o{ REVIEWS : receives
    COUPONS {
        uuid id PK
        text code UK
        numeric discount_value
        int times_used
    }
```

## Integrity and indexes

- Foreign keys prevent dangling references. Product deletion deactivates the product, preserving the catalog reference and all historical snapshots. A category in use cannot be deleted.
- Stock and money are nonnegative. Quantities are positive. Rating is bounded from one to five on a review. Status and discount type values are checked in SQL.
- Each purchase records item names, images, prices and quantities from checkout. Coupon code and discount stay on the purchase even if the coupon later changes or is deleted.
- The catalog indexes active status with created time and separately indexes category. Customer history is indexed by account and created time. Order child records, stock logs and return status have dedicated indexes. Case-insensitive substring search currently scans matching catalog rows.
- Order and inventory changes are serialized by PostgreSQL row locks. Unique constraints remain authoritative for duplicate registrations, reviews and return requests.

The migration initializes an empty target schema. Importing old records requires a MongoDB export, stable ObjectId-to-UUID mappings, ordering inserts by references, and validation of legacy status, money, address and orphan data.
