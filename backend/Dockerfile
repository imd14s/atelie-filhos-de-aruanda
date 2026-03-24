FROM maven:3.9.6-eclipse-temurin-21-alpine AS builder
WORKDIR /build
COPY pom.xml .
RUN mvn dependency:go-offline -B
COPY src ./src
RUN mvn clean package -DskipTests

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app
RUN addgroup -S spring && adduser -S spring -G spring
RUN mkdir -p /app/uploads && chown -R spring:spring /app
COPY --from=builder /build/target/ecommerce-core-0.0.1-SNAPSHOT.jar app.jar
USER spring
# Cloud Run / Koyeb standard port (default 8000 as requested)
EXPOSE 8000

# Shell form specifically to allow dynamic PORT substitution
ENTRYPOINT java -Duser.timezone=UTC -Dserver.port=${PORT:-8000} -jar app.jar
