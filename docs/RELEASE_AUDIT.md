# Java release audit

## Verified

- The Java preview serves the storefront and API from HTTPS on Render in Singapore, with its own PostgreSQL database and synthetic catalog. The customer browser workflow and database readiness passed.
- The catalog retained its original creation timestamps across a verified redeploy.
- The original MERN code is preserved on `backup/mern-before-java-migration`. The Java draft removes the old runtime files and obsolete screenshots.
- The checkout integration tests cover competing buyers, overlapping baskets, rollback, idempotent submissions and one-time inventory restoration.
- GitHub Actions verified Maven, PostgreSQL, the one-off importer, Docker image build, Compose readiness and volume persistence on the cleanup commit. [Cleanup CI](https://github.com/thrinay296/cartify-ecommerce/actions/runs/48282028608)
- The storefront syntax check parsed 16 scripts across 23 HTML and JavaScript files. A focused local test covered quantity bounds and integers. A Git-history search for selected private-key and provider credential signatures returned no matches. This was a pattern-based check.

## Dependency review

The packaged JAR was checked against OSV. The dependency update raises Jackson, Commons Lang, Log4j API, Tomcat and PostgreSQL JDBC to versions that returned no matches in the package-specific follow-up query. The full package scan and CI must be repeated after dependency resolution.

Spring Boot 3.5.16 is the final open-source release in its line. The scan also identified advisories on Spring Framework 6.2.19. The application uses JSON REST controllers and static HTML rather than Spring MVC SSE fragment rendering or XSLT views. The presence of an advisory does not establish reachability through Cartify. A supported Spring Boot upgrade and regression run are required before treating the stack as production-ready. [Spring Boot support notice](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/)

## Outstanding verification

- The hosted admin journey passed with an authorized preview administrator. See the [test report](TEST_REPORT.md).
- Run hosted Razorpay test checkout, capture and webhook verification with authorized test credentials. Provider-mocked service tests passed. A scheduled job expires unstarted online reservations after 30 minutes. Reservations that already have a provider order need payment reconciliation or admin cancellation. Full-order cancellation refunds and per-item refund reconciliation are separate workflows.
- Customer profile editing and saved shipping addresses are implemented on the review branch. Verify them on the hosted preview before approval.
- Confirm the supported dependency upgrade, finish the complete manual audit, and review the final draft before approving a merge. After that merge, repeat the public deployment checks.
