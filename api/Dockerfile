# Builds and runs the API under test from the vendored source (see api/SOURCE_COMMIT).
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /api
COPY pom.xml .
COPY src ./src
RUN mvn -B -q -Dmaven.test.skip=true package

FROM eclipse-temurin:21-jre
COPY --from=build /api/target/*.jar /app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app.jar"]
