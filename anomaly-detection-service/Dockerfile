# Build context is the repository root (see docker-compose.yml)
FROM maven:3.9-eclipse-temurin-17 AS build
WORKDIR /build
COPY proto /proto
COPY anomaly-detection-service/pom.xml .
COPY anomaly-detection-service/src ./src
RUN mvn -q -DskipTests package

FROM eclipse-temurin:17-jre
WORKDIR /app
COPY --from=build /build/target/*.jar app.jar
EXPOSE 8082 9091
ENTRYPOINT ["java", "-jar", "app.jar"]
