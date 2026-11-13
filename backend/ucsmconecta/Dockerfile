# ==============================================================================
# Etapa 1: Build con Maven y JDK 25
# ==============================================================================
FROM maven:3.9.11-eclipse-temurin-25-alpine AS builder

WORKDIR /build

# Copiar pom.xml y descargar dependencias en capa de caché
COPY pom.xml .
RUN mvn dependency:go-offline -B

# Copiar código fuente y compilar el paquete ejecutable
COPY src ./src
RUN mvn clean package -B -DskipTests

# ==============================================================================
# Etapa 2: Imagen de Ejecución Ligera y Segura con JRE 25
# ==============================================================================
FROM eclipse-temurin:25-jre-alpine

ENV TZ=America/Lima
# Sesiones de la web guardadas en el volumen de la clave JWT, para que sobrevivan a un reinicio
ENV SERVER_SERVLET_SESSION_STORE_DIR=/var/ucsmconecta/keys/sessions
ENV JAVA_OPTS="-XX:+UseG1GC -XX:MaxRAMPercentage=75.0 -XX:InitialRAMPercentage=50.0 -XX:+ExitOnOutOfMemoryError -Duser.timezone=America/Lima -Djava.awt.headless=true"

# Instalar dependencias de fuentes para Apache POI (autoSizeColumn) y zona horaria
RUN apk add --no-cache fontconfig ttf-dejavu tzdata

# Crear usuario y grupo sin privilegios de root por seguridad
RUN addgroup -S appgroup && adduser -S appuser -G appgroup

WORKDIR /app

# Crear directorio para almacenamiento de códigos QR y asignar permisos
RUN mkdir -p /var/ucsmconecta/qrcodes /var/ucsmconecta/keys && chown -R appuser:appgroup /var/ucsmconecta/qrcodes /var/ucsmconecta/keys /app

# Copiar artifact generado desde la etapa de construcción
COPY --from=builder --chown=appuser:appgroup /build/target/*.jar /app/app.jar

# Cambiar al usuario sin privilegios
USER appuser

EXPOSE 7550 8080

VOLUME ["/var/ucsmconecta/qrcodes", "/var/ucsmconecta/keys"]

ENTRYPOINT ["sh", "-c", "exec java $JAVA_OPTS -jar /app/app.jar"]
