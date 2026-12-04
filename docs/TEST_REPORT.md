# Test report

## Environment

Verification used Windows, Java 21.0.13.1, Maven 3.9.11 and a disposable PostgreSQL 16.14 database. The integration suite ran through the real Spring Security filter chain, Spring MVC, Flyway and Hibernate. It used a local PostgreSQL process through the documented test database variables. The PostgreSQL schema was validated at app startup. Docker Desktop was unavailable in this environment, so the Dockerfile and Compose configuration were reviewed without executing a container build.

## Automated build and tests

`mvn -f spring-backend/pom.xml clean verify` completed successfully. Seven tests ran, with zero failures, errors or skips.

| Test suite | Checks | Result |
|---|---|---|
| `CouponServiceTest` | Decimal rounding and normalized codes, flat-discount cap and usage, expiry and exhaustion | 3 passed |
| `CartifyApiTest` | Static storefront and OpenAPI, invalid UUID mapping, JWT and BCrypt, customer/admin catalog and checkout, coupon use, ownership, delivery and return approvals, inventory logs | Passed |
| `CartifyApiTest` | Invalid quantities and coupon failure after stock changes, with no order committed and unchanged stock and logs | Passed |
| `CartifyApiTest` | Concurrent last-item purchase and repeat cancellation, with one successful buyer and one stock conflict | Passed |
| Frontend syntax | JavaScript files and inline HTML scripts parsed with Node.js | 15 passed |

Mockito runs as a Java agent in Surefire. An earlier Windows run stalled during dynamic attachment and the abandoned JVMs consumed connections on the disposable database. The successful run used the explicit agent and a restarted PostgreSQL process.

## Packaged runtime

The packaged jar started against PostgreSQL on Windows and served the original storefront and admin pages. A headless Chrome smoke test passed admin login and category/product creation, customer registration, catalog search, cart, checkout, order history, admin delivery, customer return submission, and admin approval. The browser reported no uncaught page errors.

## Remaining scope

- Existing MongoDB records and live production traffic were outside the verification environment. PostgreSQL starts with a new schema.
- Card and UPI payment methods stay pending. Returns record manually completed refund status, and no payment gateway was part of the test.
- Guest cart state remains in browser storage. The separately verified authenticated cart endpoints persist and clear carts in PostgreSQL.
- Compose startup and image creation remain unverified here.
