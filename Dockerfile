# Runs the API test suite. The API's address comes from API_BASE_URL (see docker-compose.yml).
FROM maven:3.9-eclipse-temurin-21
WORKDIR /suite
COPY pom.xml .
RUN mvn -B -q dependency:go-offline
COPY src ./src
# Waits until the API answers, then runs the tests; the container fails if any test fails.
CMD ["sh", "-c", "curl -sf --retry 30 --retry-delay 2 --retry-connrefused \"$API_BASE_URL/api/tables\" > /dev/null && mvn -B test"]
