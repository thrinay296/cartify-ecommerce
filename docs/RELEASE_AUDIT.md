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

The Spring Boot 3.5 line reached the end of open-source support at 3.5.16. The project upgraded to Spring Boot 4.1.3, Spring Framework 7.0.11 and Jackson 3. The local Java 21 Maven build passed all 17 tests against PostgreSQL after the upgrade. OSV returned no advisory matches for all 95 mapped libraries in the locally packaged Spring Boot 4 application JAR. This package scan covers the JAR, and the container OS and hosting platform have separate dependencies. [Spring Boot 3.5 support notice](https://spring.io/blog/2026/06/25/spring-boot-3-5-16-available-now/)

## Outstanding verification

- The hosted admin journey passed with an authorized preview administrator. See the [test report](TEST_REPORT.md).
- Run hosted Razorpay test checkout, capture and webhook verification with authorized test credentials. Provider-mocked service tests passed. A scheduled job expires unstarted online reservations after 30 minutes. Reservations that already have a provider order need payment reconciliation or admin cancellation. Full-order cancellation refunds and per-item refund reconciliation are separate workflows.
- The hosted customer walkthrough passed profile editing and saved shipping addresses, including reuse at checkout.
- Finish the complete manual audit and review the final draft before approving a merge. After that merge, repeat the public deployment checks.
