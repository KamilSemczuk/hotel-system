# Etap 1: budowanie aplikacji Spring Boot
FROM maven:3.9-eclipse-temurin-21 AS build

WORKDIR /app

# Kopiowanie konfiguracji Maven
COPY pom.xml .

# Pobieranie zależności z wykorzystaniem cache
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B dependency:go-offline

# Kopiowanie kodu aplikacji
COPY src ./src

# Budowanie aplikacji
RUN --mount=type=cache,target=/root/.m2 \
    mvn -B -DskipTests package

# Etap 2: uruchomienie aplikacji
FROM eclipse-temurin:21-jre

WORKDIR /app

COPY --from=build /app/target/*.jar app.jar

EXPOSE 8080

ENTRYPOINT ["java", "-jar", "app.jar"]