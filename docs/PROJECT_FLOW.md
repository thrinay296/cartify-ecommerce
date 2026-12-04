# Project flow

## Registration and login

The form in `frontend/register.html` or `login.html` calls `apiFetch`. `AuthController` validates the request, then `AccountService` normalizes the email and registers a customer or verifies BCrypt. On success the response includes the signed two-hour JWT and account summary. `auth.js` stores them for the browser navigation. For subsequent requests, `apiFetch` attaches the token to the Authorization header. The Spring Security JWT path verifies the signature and expiry, reloads the account, and supplies a UUID principal and database-backed role to the controller.

## Browse and cart

The storefront search or filter form updates query parameters in `home.js`. `CatalogController` reads them, and `CatalogService.browse` builds a Spring Data specification and page request. PostgreSQL filters active records and sorts with a UUID tie-breaker. The response drives cards and pagination controls. Product detail fetches the catalog item and its reviews. Add to Cart changes browser storage and refreshes the badge. The authenticated Cart API independently supports whole-cart persistence. Checkout submits browser lines and clears the matching server cart after a successful purchase.

## Checkout and inventory

```mermaid
sequenceDiagram
    participant Browser as Checkout page
    participant API as OrderController
    participant Service as OrderService
    participant DB as PostgreSQL
    Browser->>API: Submit UUIDs, quantities, address, method, optional coupon
    API->>Service: Validated checkout and authenticated account
    Service->>DB: Lock account and products in UUID order
    Service->>DB: Validate stock, save stock changes and logs
    opt Coupon supplied
        Service->>DB: Lock coupon, recheck eligibility, increment usage
    end
    Service->>DB: Insert purchase, snapshots, and first status
    Service->>DB: Clear server cart and commit
    Service-->>API: Purchase view
    API-->>Browser: 201 and order UUID
    Browser->>Browser: Clear browser cart and open order history
```

The browser coupon quote is an estimate. Checkout recalculates prices from the catalog, caps discounts at the subtotal, then applies shipping of 5.99 below a 55.00 subtotal. A failure rolls back earlier changes. Payment method is retained with a pending payment state.

## Admin and customer service

- The dashboard loads product counts, orders and pending returns. Server role checks protect administrator endpoints even if a browser forges its local role display.
- Admin creates a category and product through the forms in `admin/products.html`. Product creation and stock adjustments add a stock log. Deactivation removes the item from public listings.
- In `admin/orders.html`, a status dropdown sends a PUT. The service locks the order, applies the state machine and adds a history row. Pending or processing can be cancelled, which restores stock once. Processing proceeds to shipped, then delivered.
- The customer's order history displays a return button for each delivered item. The return service checks ownership, delivery and membership of the item. The dashboard's returns panel filters pending requests and supports approval or rejection. The refunded status records manual completion and restores stock once.
- The product review form sends rating and comment. The catalog service locks the product, inserts the review and recomputes the stored count and average. Owner or admin deletion recomputes the same values.
