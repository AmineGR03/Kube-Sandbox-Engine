FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /src
# Dependencies first: this layer is reused until pom.xml changes.
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Tests need Docker (Testcontainers), so they run in the pipeline before this build.
RUN mvn -B -q package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
# Security fixes released after the base image was published.
RUN apk upgrade --no-cache
RUN addgroup -g 10001 app && adduser -D -H -u 10001 -G app app
COPY --from=build /src/target/clinic-booking.jar app.jar
# Numeric so Kubernetes can verify runAsNonRoot.
USER 10001:10001
ARG GIT_COMMIT=unknown
ENV APP_COMMIT=$GIT_COMMIT
EXPOSE 8080
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "app.jar"]
