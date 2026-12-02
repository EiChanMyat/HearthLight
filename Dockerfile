# Stage 1: build the app with Maven
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
COPY src ./src
RUN mvn -B -q -DskipTests package

# Stage 2: a small image that only runs the finished jar
FROM eclipse-temurin:21-jre
WORKDIR /app
COPY --from=build /app/target/*.jar app.jar
# Render tells the app which port to use through the PORT variable (see application.properties).
# Settings tuned for a small 512 MB server.
ENTRYPOINT ["java", "-XX:+UseSerialGC", "-XX:MaxRAMPercentage=65", "-XX:TieredStopAtLevel=1", "-jar", "app.jar"]
