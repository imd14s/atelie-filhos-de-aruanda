# Build stage
FROM maven:3.9-eclipse-temurin-21-alpine AS build
WORKDIR /app
COPY pom.xml .
COPY checkstyle.xml .
COPY pmd.xml .
COPY src ./src
RUN mvn clean package -DskipTests

# Run stage
# Imagem Debian-based em vez de Alpine: o Conscrypt JNI requer glibc + libstdc++,
# que não existem no musl do Alpine. Sem isso a JVM cai no JSSE padrão e o WAF
# do Melhor Envio bloqueia o TLS handshake.
FROM eclipse-temurin:21-jre
RUN apt-get update && apt-get install -y curl && rm -rf /var/lib/apt/lists/*
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8000
ENTRYPOINT ["java", "-jar", "app.jar"]
