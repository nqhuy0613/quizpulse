FROM maven:3-eclipse-temurin-17 AS builder
WORKDIR /workspace
COPY pom.xml .
RUN mvn -B -q -DskipTests dependency:go-offline
COPY src ./src
RUN mvn -B -DskipTests package

FROM eclipse-temurin:17-jre-alpine
WORKDIR /app
RUN addgroup -S app && adduser -S app -G app
COPY --from=builder --chown=app:app /workspace/target/quizpulse-server.jar /app/server.jar
USER app
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/server.jar"]
