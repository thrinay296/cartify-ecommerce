FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /build
COPY spring-backend/pom.xml spring-backend/
COPY spring-backend/src spring-backend/src
COPY frontend frontend
RUN mvn -B -f spring-backend/pom.xml package -DskipTests

FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y --no-install-recommends curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /build/spring-backend/target/cartify-1.0.0-SNAPSHOT.jar app.jar
USER 10001
EXPOSE 8080
ENTRYPOINT ["sh", "-ec", "if [ -n \"${RENDER_POSTGRES_URL:-}\" ] && [ -z \"${DATABASE_URL:-}\" ]; then export DATABASE_URL=\"jdbc:postgresql://${RENDER_POSTGRES_URL##*@}\"; fi; exec java -jar /app/app.jar"]
