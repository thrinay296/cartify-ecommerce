# CI and release guide

`.github/workflows/verify.yml` runs on commits to the migration branch and on pull requests. It checks out the source, uses Maven and Java 21 against a disposable PostgreSQL 16 service, tests the offline importer, builds the Docker image, checks HTTP readiness and verifies named-volume persistence. PostgreSQL trust authentication is limited to the ephemeral test service. The Compose stack uses per-run random credentials.

Inspect the GitHub Actions job output and the Maven and container steps for failures. The workflow builds and verifies without deploying to Render. A preview release is a separate operation after checks pass and account access is confirmed.

**Interview question.** Why keep deployment separate? Build checks validate the artifact. A separate release decision controls environment secrets and the target infrastructure.
