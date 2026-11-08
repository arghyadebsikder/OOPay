FROM maven:3.9.11-eclipse-temurin-21 AS build
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B dependency:go-offline
COPY src ./src
RUN mvn -B package -DskipTests
FROM eclipse-temurin:21-jre
WORKDIR /app
RUN useradd --system --uid 10001 oopay && chown oopay /app
COPY --from=build /workspace/target/oopay-1.0.0.jar app.jar
USER oopay
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
