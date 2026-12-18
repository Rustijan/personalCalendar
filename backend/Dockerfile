# Stage 1: build the jar with Maven. This stage is thrown away afterwards.
FROM maven:3.9-eclipse-temurin-25 AS build
WORKDIR /app
# Download dependencies first: Docker reuses this layer while pom.xml is unchanged.
COPY pom.xml .
RUN mvn -B -ntp dependency:go-offline
COPY src ./src
# Tests run separately (they start their own PostgreSQL in Docker).
RUN mvn -B -ntp package -DskipTests

# Stage 2: only the Java runtime and the jar, run as a normal user, not root.
FROM eclipse-temurin:25-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=build /app/target/personal-calendar-*.jar app.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
