# Deploy an isolated preview

`render.yaml` declares a separate Docker web service and managed PostgreSQL instance on the free tier, deploys the selected Blueprint branch in Singapore and disables automatic deployment. Render's official documentation lists 15-minute idle suspension, 750 free compute hours per workspace each month and 30-day expiry for free PostgreSQL. Treat the free blueprint as a temporary interview demo. [Render free limits](https://render.com/docs/free) · [Docker hosting](https://render.com/hosting/docker)

1. In your authorized Render workspace, check the available free database slot and quota. Select a new preview service/database rather than the existing Express service. Review and accept the independent Blueprint only if both resources are free.
2. The Blueprint supplies the internal PostgreSQL connection string and database credentials. The container converts the connection string to a JDBC URL and supplies the username and password separately. For custom hosting, set `DATABASE_URL` to a complete JDBC URL. Render generates the JWT secret. Set optional admin bootstrap values and only authorized Razorpay test values through the service environment. Review database access settings before provisioning.
3. After deployment, verify `/ready`, load the storefront, and complete a temporary customer and admin walkthrough. Use a synthetic dataset. Verify Razorpay test webhooks only after the provider account and public HTTPS URL are available.
4. Keep the old Express app and MongoDB deployment in place. Roll back the independent preview through the Render dashboard and restore PostgreSQL from a verified backup if a database change requires it.

The [Singapore Java preview](https://cartify-spring-preview.onrender.com/) is live. Check [readiness](https://cartify-spring-preview.onrender.com/ready) for database connectivity and [project status](PROJECT_STATUS.md) for verified workflows and limitations.

**Interview question.** Why use an external managed database? Render's app filesystem is ephemeral. PostgreSQL must survive container and service restarts independently.
