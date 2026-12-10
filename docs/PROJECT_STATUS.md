# Project status

| Area | State |
|---|---|
| Original Storefront and Express backend | Preserved; Spring serves the migration storefront separately |
| Docker and PostgreSQL | Compose volume, database startup dependency and application readiness are configured |
| Offline MongoDB import | Parameterized, transactional import with dry-run and sample fixture tests |
| Payments | COD and Razorpay test checkout integration; signed capture, signed webhook and full cancellation refund paths |
| Security | JWT and ownership review, bounded authentication limits, sanitized error logging, SQL parameter binding and storefront escaping |
| CI | Maven, PostgreSQL, importer and container checks passed on preview commit `338f1fd` |
| Deployment | Separate Render preview running Spring Boot and managed PostgreSQL in Singapore |
| Live systems | Existing Express deployment and production MongoDB were left outside the test environment |

See [test report](TEST_REPORT.md) for observed results. The public customer and authenticated admin journeys passed on the [Java preview](https://cartify-spring-preview.onrender.com/). Razorpay checkout and signed webhook delivery require an authorized Razorpay test account with USD eligibility. Unstarted online reservations expire after 30 minutes. Orders with a provider reference require payment reconciliation or authorized cancellation. Online per-item refund automation remains outside the full cancellation refund path.
