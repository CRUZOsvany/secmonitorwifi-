# SecMonitor — Monitor de Seguridad Domiciliaria
**Telmex / Izzi + Fedora Linux 41**
Stack: Spring Boot 3.2 · Thymeleaf · MySQL · WebSocket STOMP · Spring Security

---

## Requisitos previos

```bash
# Java 21
java -version

# Maven
mvn -version

# MySQL corriendo (desde tu Fedora)
sudo systemctl status mysqld
```

---

## 1. Crear la base de datos MySQL

```sql
CREATE DATABASE secmonitor CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci;
CREATE USER 'secuser'@'localhost' IDENTIFIED BY 'TU_PASSWORD';
GRANT ALL PRIVILEGES ON secmonitor.* TO 'secuser'@'localhost';
FLUSH PRIVILEGES;
```

---

## 2. Configurar application.properties

Edita `src/main/resources/application.properties`:

```properties
spring.datasource.password=TU_PASSWORD_AQUI
secmonitor.events-file=/opt/security-monitor/events.json
```

---

## 3. Configurar sudo para firewall-cmd (CRÍTICO)

El backend necesita ejecutar comandos de firewalld sin contraseña:

```bash
sudo visudo
# Agregar al final:
tuusuario ALL=(ALL) NOPASSWD: /usr/sbin/firewall-cmd
```

---

## 4. Cambiar credenciales del dashboard

En `SecurityConfig.java`, cambia:
```java
.username("cris")
.password(encoder.encode("TU_PASSWORD"))
```

---

## 5. Correr el proyecto

```bash
# Desde IntelliJ: clic en Run en SecMonitorApplication.java
# O desde terminal:
cd secmonitor/
mvn spring-boot:run

# Acceder en el navegador:
http://localhost:8080
```

---

## 6. Asegurar que monitor.py esté corriendo

```bash
sudo systemctl status security-monitor
# Si no está activo:
sudo systemctl start security-monitor
# Ver eventos en tiempo real:
tail -f /opt/security-monitor/events.json
```

---

## Estructura del proyecto

```
secmonitor/
├── pom.xml
└── src/main/
    ├── java/mx/itc/secmonitor/
    │   ├── SecMonitorApplication.java     ← punto de entrada
    │   ├── model/
    │   │   ├── SecurityEvent.java         ← entidad evento
    │   │   └── BlockedIp.java             ← entidad IP bloqueada
    │   ├── repository/
    │   │   ├── SecurityEventRepository.java
    │   │   └── BlockedIpRepository.java
    │   ├── service/
    │   │   ├── EventPollerService.java    ← lee events.json → WebSocket
    │   │   └── FirewallService.java       ← ejecuta firewall-cmd
    │   ├── controller/
    │   │   ├── DashboardController.java   ← vistas HTML
    │   │   └── ApiController.java         ← API REST /api/*
    │   └── config/
    │       ├── WebSocketConfig.java       ← STOMP config
    │       └── SecurityConfig.java        ← login / acceso
    └── resources/
        ├── application.properties
        ├── templates/
        │   ├── actual/index.html          ← vista Estado Actual
        │   └── historial/index.html       ← vista Historial
        └── static/
            ├── css/main.css
            └── js/ws-client.js            ← cliente WebSocket
```

---

## Para distribuir a otras PCs

```bash
# 1. Compilar en JAR ejecutable
mvn clean package -DskipTests

# 2. El JAR queda en:
ls target/secmonitor-1.0.0.jar

# 3. Correr en cualquier PC con Java 21 + MySQL:
java -jar target/secmonitor-1.0.0.jar \
     --spring.datasource.url=jdbc:mysql://localhost:3306/secmonitor \
     --spring.datasource.password=TU_PASS \
     --secmonitor.events-file=/ruta/a/events.json
```

El JAR incluye el servidor Tomcat embebido — no necesitas instalar nada más.
