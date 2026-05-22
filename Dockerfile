# Dockerfile para la aplicación Spring Boot

# Usar imagen base de Java
# FROM eclipse-temurin:17-jdk-alpine AS build

# Usar una imagen de Maven con JDK 17 para compilar (más estándar)
FROM maven:3.9.6-eclipse-temurin-17 AS build

WORKDIR /app

# --- NUEVO: Forzar variables de entorno para UTF-8 ---
ENV LANG=C.UTF-8
ENV LC_ALL=C.UTF-8

# Copiar archivos de Maven
COPY pom.xml .
COPY mvnw .
COPY .mvn .mvn

# Descargar dependencias
#RUN ./mvnw dependency:go-offline -B

# --- MODIFICADO: Añadir el parámetro de encoding directamente al comando ---
RUN mvn package -DskipTests -Dproject.build.sourceEncoding=UTF-8

# Copiar código fuente
COPY src src

# Compilar aplicación
RUN ./mvnw package -DskipTests

# Imagen final
FROM eclipse-temurin:17-jre

WORKDIR /app

# Copiar JAR desde build stage
COPY --from=build /app/target/*.jar app.jar

# Crear directorio para logs
RUN mkdir -p /app/logs

# Exponer puerto
EXPOSE 8080

# Ejecutar aplicación
ENTRYPOINT ["java", "-jar", "app.jar"]
