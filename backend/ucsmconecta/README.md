# UCSMConecta - Backend API & Authorization Server

**UCSMConecta** es la plataforma backend de alta disponibilidad diseñada para la Universidad Católica de Santa María (UCSM) para la gestión integral de congresos académicos, registro masivo e individual de participantes, emisión de credenciales con códigos QR seguros, control de aforo en tiempo real vía WebSockets, marcaje de asistencias y entrega de refrigerios.

El sistema está construido con **Kotlin** y **Spring Boot 4.1**, utilizando **Spring Authorization Server** como proveedor de identidad OAuth2/OIDC centralizado.

---

## 🛠️ Stack Tecnológico

| Categoría | Tecnología / Librería | Descripción |
| :--- | :--- | :--- |
| **Lenguaje** | Kotlin 2.3.21 / JDK 25 | Código conciso, seguro contra nulos y concurrente |
| **Framework Principal** | Spring Boot 4.1.2 | Framework base empresarial |
| **Autenticación & Seguridad** | Spring Authorization Server & OAuth2 Resource Server | OAuth2 / OpenID Connect con Tokens JWT firmados RSA |
| **Persistencia** | Spring Data JPA / Hibernate | ORM y control transaccional |
| **Base de Datos** | PostgreSQL 16+ | Base de datos relacional con UUIDv7 e índices parciales |
| **Comunicación Tiempo Real** | Spring STOMP / WebSockets | Notificaciones push de aforo y trabajos en segundo plano |
| **Procesamiento Asíncrono** | Spring `@EnableAsync` / TaskExecutors | Hilos secundarios para importación masiva |
| **Generación de Códigos QR** | ZXing 3.5.3 (Google) | Generación física PNG y Hashes SHA-256 |
| **Procesamiento de Archivos** | Apache POI 5.2.5 | Lectura y validación de plantillas Excel (`.xlsx`) |
| **Contenedorización** | Docker & Docker Compose | Despliegue estandarizado de multi-stage build |

---

## 🏛️ Arquitectura del Sistema y Flujo Completo

```
                                  +-------------------------------------+
                                  |     UCSMConecta Backend Platform    |
                                  +-------------------------------------+
                                                     |
       +---------------------------------------------+---------------------------------------------+
       |                                             |                                             |
       v                                             v                                             v
+-------------------------------+         +-------------------------------+         +-------------------------------+
|  1. Autenticación e Identidad |         |   2. Gestión de Congresos     |         |  3. Inscripción Participantes |
|  - Spring Authorization Server|         |  - Escuelas Profesionales     |         |  - Generación UUIDv7          |
|  - Login Personalizado        |         |  - Días, Bloques y Salas      |         |  - Token QR + Hash SHA-256    |
|  - Emisión de Token JWT RSA   |         |  - Control de Aforo Max       |         |  - Importación Masiva Excel   |
+-------------------------------+         +-------------------------------+         +-------------------------------+
       |                                             |                                             |
       +---------------------------------------------+---------------------------------------------+
                                                     |
       +---------------------------------------------+---------------------------------------------+
       |                                                                                           |
       v                                                                                           v
+------------------------------------+                                     +------------------------------------+
|  4. Asistencia & Control Móvil     |                                     |  5. Notificaciones en Tiempo Real  |
|  - App Móvil para Colaboradores    |                                     |  - WebSocket STOMP (`/topic/...`)  |
|  - Escaneo QR / DNI                |                                     |  - Estado Importación Masiva       |
|  - Entrega Controlada Refrigerios  |                                     |  - Aforo Instantáneo de Sesiones   |
+------------------------------------+                                     +------------------------------------+
```

### 1. Flujo de Autenticación y Seguridad (OAuth2 / OIDC)
1. **Página de Login Personalizada:** Presenta una interfaz institucional customizada en Thymeleaf (`resources/templates/login.html`), validación en tiempo real de correos electrónicos y persistencia "Recuérdame" segura.
2. **Autorización y Emisión JWT:** Al autenticar exitosamente contra `UserAccount`, Spring Authorization Server emite un `access_token` JWT firmado mediante pares de llaves RSA en `/oauth2/token`.
3. **Control de Acceso Basado en Roles (RBAC):** Protege los endpoints del servidor de recursos con roles institucionales (`SUPER_ADMIN`, `ADMIN`, `ORGANIZER`, `COLLABORATOR`, `PARTICIPANT`).

### 2. Flujo de Inscripción de Participantes y Generación de QR
El registro de un participante se puede realizar por 3 vías:
* **Importación Masiva (Excel):** Un administrador sube un archivo `.xlsx`. El backend responde con `HTTP 202 Accepted` y procesa las filas de forma **asíncrona en segundo plano**. Por cada fila exitosa:
  1. Crea o reutiliza la `Person` y `UserAccount` asignando UUIDv7.
  2. Crea la matrícula en el congreso (`ParticipantCongress`).
  3. Genera una imagen física `.png` del Código QR único en `/var/ucsmconecta/qrcodes` y guarda su digest **SHA-256** en la BD (`qr_token_hash`).
  4. Al concluir, notifica el resultado mediante el canal WebSocket `/topic/congresses/{code}/import-jobs`.
* **Inscripción Individual Web (Panel Admin):** Endpoint síncrono que registra al participante y genera automáticamente su código QR PNG y token SHA-256.
* **Inscripción Móvil en Campo (Colaborador):** Endpoint utilizado en la app de colaboradores para registrar participantes de última hora, generando inmediatamente su código QR institucional.

### 3. Flujo de Inscripción a Sesiones y Control de Aforo
* El participante selecciona las ponencias de su interés desde la app móvil (`MeRegistrationService`).
* El backend valida que la ubicación (sala/auditorio) no supere su capacidad máxima (`capacity`).
* Al realizarse o cancelarse una inscripción a una sesión, el servidor emite una alerta WebSocket inmediata a `/topic/congresses/{code}/sessions/{sessionCode}/capacity` para refrescar los contadores en las pantallas administrativas.

### 4. Flujo de Marcaje de Asistencia y Entrega de Refrigerios
* **Asistencia:** El colaborador escanea el código QR o ingresa el DNI del participante. El backend valida la inscripción activa en el bloque horario actual y la sala correspondiente antes de marcar la asistencia (`AttendanceStatus.PRESENT`).
* **Refrigerios:** Valida los límites del congreso (`dailyRefreshmentLimit` y `maxRefreshmentsAllowed`) e impide duplicidades en la entrega diaria.

---

## ⚙️ Configuración de Archivos `application.yml`

El backend utiliza Spring Profiles para gestionar las configuraciones de acuerdo al entorno de ejecución.

### 🟢 1. Ejemplo para Desarrollo (`src/main/resources/application-dev.yml`)

Este perfil habilita trazas detalladas, impresión de consultas SQL y relaja ciertas restricciones de cookies HTTPS para pruebas en `localhost`:

```yaml
spring:
  application:
    name: ucsmconecta-dev

  datasource:
    url: jdbc:postgresql://localhost:5432/ucsmconecta_v2_db
    username: postgres
    password: postgres_dev_password
    driver-class-name: org.postgresql.Driver

    hikari:
      maximum-pool-size: 15
      minimum-idle: 3
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
      leak-detection-threshold: 60000

  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        format_sql: true
        jdbc:
          time_zone: UTC
    show-sql: true

  flyway:
    enabled: true
    locations: classpath:db/migration

  jackson:
    default-property-inclusion: non_null

server:
  port: 8080
  error:
    include-message: always
    include-binding-errors: always
    include-stacktrace: always
  servlet:
    session:
      timeout: 30m
      cookie:
        name: UCSM_SESSION_DEV
        http-only: true
        secure: false # Permite cookies HTTP en localhost sin SSL
        same-site: lax

app:
  timezone: America/Lima
  qr:
    directory: ./tmp/qrcodes # Almacenamiento local temporal para dev

logging:
  level:
    org.springframework.security: DEBUG
    org.springframework.web: DEBUG
    com.ucsm.conecta.ucsmconecta: DEBUG
```

---

### 🔴 2. Ejemplo para Despliegue en Producción (`src/main/resources/application-prod.yml`)

Este perfil está endurecido para alta concurrencia, seguridad máxima y utiliza variables de entorno dinámicas inyectadas por el sistema operativo o contenedor Docker:

```yaml
spring:
  application:
    name: ucsmconecta

  datasource:
    url: ${DB_URL:jdbc:postgresql://postgres-prod-db:5432/ucsmconecta_db}
    username: ${DB_USERNAME}
    password: ${DB_PASSWORD}
    driver-class-name: org.postgresql.Driver

    hikari:
      maximum-pool-size: 50 # Dimensionado para alta carga
      minimum-idle: 10
      connection-timeout: 30000
      idle-timeout: 600000
      max-lifetime: 1800000
      leak-detection-threshold: 60000

  jpa:
    open-in-view: false
    hibernate:
      ddl-auto: validate # Valida el esquema sin alterar la BD existente
    properties:
      hibernate:
        dialect: org.hibernate.dialect.PostgreSQLDialect
        jdbc:
          time_zone: UTC
    show-sql: false # Desactivado por rendimiento y privacidad

  flyway:
    enabled: true
    locations: classpath:db/migration

  jackson:
    default-property-inclusion: non_null

server:
  port: ${SERVER_PORT:8080}
  forward-headers-strategy: framework # Manejo seguro detrás de Nginx/Reverse Proxy

  tomcat:
    threads:
      max: 200
      min-spare: 20
    max-connections: 10000
    accept-count: 200
    connection-timeout: 20000

  error:
    include-message: never
    include-binding-errors: never
    include-stacktrace: never
    include-exception: false

  servlet:
    session:
      timeout: 30m
      cookie:
        name: UCSM_SESSION
        http-only: true
        secure: true # Obliga transmisión exclusiva por HTTPS
        same-site: lax

app:
  timezone: America/Lima
  oauth2:
    issuer: ${OAUTH2_ISSUER:https://api.ucsmconecta.org.pe} # Issuer fijo de los JWT; si no se define, se calcula de cada petición
  qr:
    directory: ${QR_STORAGE_DIRECTORY:/var/ucsmconecta/qrcodes}

logging:
  level:
    root: INFO
    org.springframework.security: WARN
    com.ucsm.conecta.ucsmconecta: INFO
```

---

## 🚀 Requisitos e Instalación Local

### Requisitos Previos
- **JDK 25** completo, con `javac` (Temurin / OpenJDK; en Fedora `java-25-openjdk-devel`)
- **Maven 3.9+** (o usar `./mvnw` incluido)
- **PostgreSQL 16+**
- **Docker & Docker Compose** (opcional para ejecución contenedorizada)

### Ejecución Local en Modo Desarrollo
Para iniciar con el perfil `dev`:
```bash
cd backend/ucsmconecta
./mvnw spring-boot:run -Dspring-boot.run.profiles=dev
```

### Ejecución en Modo Producción con Docker Compose
Para iniciar en producción con variables inyectadas:
```bash
cd backend/ucsmconecta
SPRING_PROFILES_ACTIVE=prod DB_USERNAME=postgres DB_PASSWORD=mi_pass_prod docker-compose up -d --build
```

---

## 📡 Endpoints Principales

| Módulo | Método | Endpoint | Descripción |
| :--- | :--- | :--- | :--- |
| **Auth** | `GET` | `/login` | Página personalizada de Login institucional |
| **Auth** | `POST` | `/oauth2/token` | Endpoint OAuth2 para obtención de Token JWT |
| **Participantes** | `POST` | `/api/v2/congresses/{code}/participants/import` | Importación masiva Excel (retorna HTTP 202 Accepted) |
| **Participantes** | `GET` | `/api/v2/congresses/{code}/participants/import-jobs/{jobId}` | Consulta el estado del trabajo de importación masiva |
| **Participantes** | `POST` | `/api/v1/congresses/{code}/participants` | Registro individual de participante en congreso |
| **Colaborador** | `POST` | `/api/v1/collaborator/participantes` | Registro de participante desde app móvil |
| **Colaborador** | `POST` | `/api/v1/collaborator/asistencia` | Marcaje de asistencia por DNI / QR |
| **Colaborador** | `POST` | `/api/v1/collaborator/refrigerio` | Entrega de refrigerio |
| **WebSockets** | `WS` | `/ws` | Punto de conexión STOMP WebSockets |
