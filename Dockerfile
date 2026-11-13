# syntax=docker/dockerfile:1
FROM eclipse-temurin:21-jdk-alpine AS build
WORKDIR /app

COPY .mvn/ .mvn/
COPY mvnw pom.xml ./
RUN ./mvnw dependency:go-offline -B

COPY src/ src/
RUN ./mvnw package -DskipTests -B

FROM eclipse-temurin:21-jre-alpine
WORKDIR /app

RUN addgroup -S backend && adduser -S backend -G backend
COPY --from=build /app/target/backend-*.jar app.jar
USER backend

EXPOSE 8080
ENTRYPOINT ["java", "-jar", "app.jar"]
