# API reference

Base URL `http://localhost:8080/api`. Use JSON request bodies and `Authorization: Bearer <token>` for authenticated requests. Swagger UI is at `/swagger-ui/index.html` and the generated specification is at `/v3/api-docs`.

Object and array responses retain the browser's expected keys, including UUIDs under `_id`. All listed successful requests return 200 unless marked 201. Errors use `{"message":"..."}`. Common statuses include 400 for invalid input, 401 for missing or invalid credentials, 403 for denied access, 404 for missing resources and 409 for conflicts.

| Method and path | Access | Request | Success |
|---|---|---|---|
| GET /health | Public | — | `{status,message}` |
| POST /auth/register | Public | `{name,email,password}` | 201 `{_id,name,email,role,token}` |
| POST /auth/login | Public | `{email,password}` | Same as register |
| GET /auth/me | Signed in | — | `{_id,name,email,role}` |
| PUT /auth/me | Signed in | `{name}` | Updated profile |
| GET /addresses | Signed in | — | Own saved addresses as `[{id,address}]` |
| POST /addresses | Signed in | Shipping address fields | 201 `{id,address}` |
| PUT /addresses/{id} | Owner | Shipping address fields | Updated `{id,address}` |
| DELETE /addresses/{id} | Owner | — | 204 |
| GET /categories | Public | — | Category array |
| POST /categories | Admin | `{name,description?,image?}` | 201 category |
| PUT /categories/{id} | Admin | Same category fields | Category |
| DELETE /categories/{id} | Admin | — | `{message}` |
| GET /products | Public | `category,search,minPrice,maxPrice,sort,featured,page,limit` query | `{products,total,page,pages}` |
| GET /products/{id} | Public | — | Product |
| POST /products | Admin | `{name,category,price,description?,compareAtPrice?,images?,stock?,isFeatured?,isActive?}` | 201 product |
| PUT /products/{id} | Admin | Same product fields, renamed or repriced as needed | Product |
| DELETE /products/{id} | Admin | — | `{message}` |
| GET /admin/products | Admin | `page,limit` query | Catalog page including inactive products |
| GET /products/{id}/stock-log | Admin | — | `[{change,reason,date}]` |
| GET /cart | Signed in | — | `{user,items}` |
| PUT /cart | Signed in | `{items:[{product,quantity}]}` | `{user,items}` |
| DELETE /cart | Signed in | — | `{message}` |
| POST /orders | Signed in | `{items:[{product,quantity}],shippingAddress,paymentMethod?,couponCode?}` | 201 order |
| GET /orders/mine | Signed in | — | Order array owned by caller |
| GET /orders/{id} | Owner or admin | — | Order |
| PUT /orders/{id}/cancel | Owner | — | Cancels a pending cash-on-delivery order and restores stock once. Repeating the request returns the cancelled order. |
| GET /orders | Admin | — | Order array with customer identity summaries |
| PUT /orders/{id}/status | Admin | `{status,note?}` | Updated order |
| POST /coupons/validate | Signed in | `{code,orderTotal}` | `{valid,code,discountAmount}` |
| GET /coupons | Admin | — | Coupon array |
| POST /coupons | Admin | `{code,discountType?,discountValue,minOrderAmount?,expiresAt?,isActive?,usageLimit?}` | 201 coupon |
| PUT /coupons/{id} | Admin | Same coupon fields | Coupon |
| DELETE /coupons/{id} | Admin | — | `{message}` |
| POST /returns | Order owner | `{order,orderItemId,reason,comment?}` | 201 return |
| GET /returns/mine | Signed in | — | Return array |
| GET /returns | Admin | Optional `status` query | Return array with customer identity summaries |
| PUT /returns/{id} | Admin | `{status}` | Updated return |
| GET /reviews/product/{id} | Public | — | Review array |
| POST /reviews | Signed in | `{product,rating,comment?}` | 201 review |
| DELETE /reviews/{id} | Review owner or admin | — | `{message}` |

## Response shapes

- Category has `_id,name,slug,description,image`. Product has `_id,name,description,price,compareAtPrice,category,images,stock,rating,numReviews,isFeatured,isActive,createdAt,updatedAt`.
- Cart items have `product,name,price,image,quantity`. The browser guest cart uses local storage.
- Order has `_id,user,shippingAddress,coupon,itemsPrice,shippingPrice,totalPrice,payment,status,createdAt,updatedAt,order_items,status_history`. Each order item adds `_id` to its product snapshot. `shippingAddress` accepts `fullName,phone,line1,line2,city,state,postalCode,country`, with `line2` optional.
- Coupon has `_id,code,discountType,discountValue,minOrderAmount,expiresAt,isActive,usageLimit,timesUsed`. Expiry is ISO 8601 UTC. A null expiry or limit removes that restriction on update.
- Return has `_id,order,orderItemId,user,reason,comment,status,createdAt,updatedAt`. The `order` field contains its identifier. Review has `_id,product,user,userName,rating,comment,createdAt`.
- The catalog defaults to page 1 and 12 items, with a maximum of 100 per page. `sort` supports `price_asc`, `price_desc` and `rating`; the default is newest. `paymentMethod` accepts `cod`, `card` and `upi`, with COD as the default. All payment records begin pending.

## Phase 2 additions

| Method and path | Access | Request or response |
|---|---|---|
| GET /ready (outside /api) | Public | Database readiness, 200 or 503 |
| GET /payments/options | Public | `{online}` |
| POST /payments/{id}/start | Owner | `{key,orderId,amount,currency}` for a pending online order |
| POST /payments/{id}/confirm | Owner | `{paymentId,signature}`, returns `{status}` |
| POST /payments/webhook | Razorpay signed request | Raw JSON plus event ID and signature headers, 204 |
| POST /payments/{id}/refund | Admin | Returns refund status for a cancelled captured online order |

`POST /orders` accepts an optional UUID `Idempotency-Key` header. The order payment status includes pending, failed, paid, cancelled, refund_pending and refunded.
