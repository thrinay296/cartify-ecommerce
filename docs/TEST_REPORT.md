# Cartify test report

## Java preview verification

Preview commit `39fbdc0` passed [CI](https://github.com/thrinay296/cartify-ecommerce/actions/runs/48291089641) with 17 Maven tests, three importer tests and the Docker Compose checks. Render applied saved-address and reservation-index migrations to the existing database. The public browser walkthrough verified profile updates, adding and editing a saved shipping address, using it at checkout, and removing it afterward. The synthetic QA product used during the admin test was deactivated.

The isolated Singapore Render preview was initially deployed from `338f1fd` and successfully redeployed from `565efbb`. All four catalog records retained their original creation timestamps across that redeploy. It uses the free Docker web service and its own managed PostgreSQL instance, with synthetic catalog data.

| Check | Result |
|---|---|
| Maven clean verify | 15 passed locally, including seven PostgreSQL-backed API tests. |
| PostgreSQL concurrency | Last-item race and overlapping baskets passed. The tests checked the resulting inventory and order count. |
| Customer cancellation | Owners could cancel eligible COD orders. Another customer received 403, and repeating the request restored stock only once. |
| Importer | Three tests passed locally, including dry-run rollback against PostgreSQL. |
| GitHub Actions | Passed Maven, the importer and Docker Compose checks, including its volume persistence probe. [CI run](https://github.com/thrinay296/cartify-ecommerce/actions/runs/48280260033) |
| Public HTTPS | Readiness and OpenAPI returned 200. Chrome verified product browsing, search, category filtering, product details, registration, logout and login, cart quantity updates, COD checkout, history and cancellation. The mobile viewport showed no horizontal overflow. |
| Admin | The local and hosted workflows passed. The hosted test used the authorized admin session to create a category and product, edit stock, cancel one order, fulfill another and complete a synthetic COD return. Both cancellation and the completed return restored stock. A regular customer received HTTP 403 on the admin order listing. |
| Razorpay | Service tests passed against a mocked provider. Hosted checkout and webhook delivery require authorized test credentials. |

## Phase 2 local results

Windows, Java 21.0.13.1, Maven 3.9.11, PostgreSQL 16.14, Python 3.11 and Chrome. Tests used disposable local PostgreSQL databases and synthetic records.

| Check | Result |
|---|---|
| `mvn -f spring-backend/pom.xml clean verify` | 13 passed, 0 failures, 0 errors, 0 skipped. Jar packaged. |
| PostgreSQL/Spring MVC | 5 passed. Covers sign-up, authentication/roles and ownership, catalog search and pricing filters, cart, coupons, reviews, checkout and history, repeated checkout key, rollback, simultaneous last-item purchase, inventory restock, delivery and returns. |
| Razorpay service, mocked provider | 4 passed. Covers provider-order reuse, ownership, forged signature and amount mismatch, webhook replay and event ordering, and refund retries. |
| Coupon and auth limiter | 4 passed. Covers decimal rounding, limits and expiry, and peer counter reset. |
| `python -m unittest discover -s migration -p 'test_*.py' -v` | 3 passed. Covers relationships, BCrypt preservation, duplicates, broken references and rollback of real PostgreSQL inserts. |
| Frontend JavaScript parsing | 16 passed, including inline HTML scripts. |

## Browser and infrastructure

The packaged jar started against PostgreSQL and passed the Chrome smoke test. It verified admin login and category/product creation, customer registration, catalog search, cart and Cash on Delivery checkout, order history, status progression through delivery, a customer return request, and administrator approval. The smoke test reported no uncaught browser exceptions.

Docker Desktop and WSL were unavailable on Windows. GitHub Actions ran the container checks on Linux. Run 47312194010 passed Maven, the PostgreSQL importer checks, Docker image build, Compose startup, HTTP readiness and the named-volume marker check after stopping and restarting Compose. [Successful CI run](https://github.com/thrinay296/cartify-ecommerce/actions/runs/47312194010).

## Remaining verification

- Razorpay-hosted checkout, real delivery of signed test webhooks, and payment-method availability for USD require authorized Razorpay test credentials. The tests exercise the provider boundary with a mock.
- An isolated hosted preview requires an authorized hosting workspace. Existing deployments and live data were outside the test environment.
- Online per-item refunds require provider reconciliation. The automated full refund path applies to cancelled orders.
- The local importer fixture is synthetic. A real data cutover still requires authorized exports, backups, reconciliation and an approved target.

## Phase 1 baseline

The migration baseline at `c1b08a8` recorded 7 passing backend tests, 15 passing JavaScript syntax checks and a Chrome smoke test running the packaged app against PostgreSQL.
