# ---- Etapa 1: compilar con Maven y Java 21 ----
FROM maven:3.9-eclipse-temurin-21 AS build
WORKDIR /app
COPY pom.xml .
RUN mvn -q dependency:go-offline
COPY src ./src
RUN mvn -q -DskipTests package

# ---- Etapa 2: imagen final solo con Java ----
FROM eclipse-temurin:21-jre
WORKDIR /app
ENV TZ=America/Mexico_City
ENV RUTA_IMAGENES=/app/imagenes/
RUN mkdir -p /app/imagenes
COPY --from=build /app/target/*.jar app.jar
EXPOSE 8080
ENTRYPOINT ["java", "-jar", "/app/app.jar"]