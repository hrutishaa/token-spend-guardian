FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /src
COPY pom.xml .
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:21-jre-jammy
RUN useradd --system --uid 10001 --home /app guardian
WORKDIR /app
COPY --from=build /src/target/token-spend-guardian.jar /app/app.jar
USER guardian
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]
