# Plan de Monitoreo

**Proyecto:** Sistema de Control de Seguimiento Académico y Matrículas — Prime School
**Curso:** SI53 — Proyecto Final
**Versión:** 1.0
**Fecha:** Diciembre de 2026

---

## 1. Objetivo

Definir la estrategia de monitoreo del sistema para observar el comportamiento, el rendimiento y el estado de salud de la aplicación, detectar incidentes de forma temprana y disponer de evidencia para el mantenimiento correctivo y preventivo.

El plan cubre tres frentes:

1. **Logs estructurados** de la aplicación con niveles y rotación.
2. **Métricas y salud** expuestas por Spring Boot Actuator.
3. **KPIs, umbrales y procedimientos** de revisión y respuesta.

---

## 2. Alcance

| Componente | Monitoreo |
|---|---|
| Aplicación web (Spring Boot MVC) | Logs, salud, métricas JVM y HTTP |
| Base de datos PostgreSQL | Salud de la conexión (HikariCP + Actuator) y tiempos de consulta |
| Procesos de negocio | Matrículas, notas, asistencia y alertas tempranas |
| Programación de tareas | Revisión automática diaria de alertas |
| Servidor de aplicaciones | Tomcat 10.1 (WAR) o ejecución con Maven |

Quedan fuera de alcance las herramientas de observabilidad externas (Prometheus, Grafana, ELK), que se documentan como evolución futura.

---

## 3. Logs de aplicación

### 3.1 Configuración

La configuración se define en `src/main/resources/logback-spring.xml`:

- **Consola:** salida estándar para desarrollo y ejecución local.
- **Archivo:** `logs/app.log` con rotación diaria y por tamaño.
- **Patrón:** fecha, nivel, hilo, logger y mensaje.
- **Retención:** 30 días o 500 MB como tope total.
- **Compresión:** los archivos rotados se guardan en `.gz`.

### 3.2 Niveles

| Nivel | Uso |
|---|---|
| `DEBUG` | Diagnóstico detallado; deshabilitado por defecto en producción. |
| `INFO` | Eventos de negocio relevantes: login, matrícula, nota, asistencia, alertas. |
| `WARN` | Rechazos de negocio, validaciones, credenciales inválidas, datos duplicados. |
| `ERROR` | Errores no controlados y fallos de infraestructura. |

### 3.3 Eventos registrados

| Evento | Nivel | Datos |
|---|---|---|
| Inicio de sesión exitoso | INFO | Usuario autenticado |
| Inicio de sesión fallido | WARN | Usuario y motivo |
| Matrícula registrada | INFO | Matrícula, estudiante, sección, periodo y vacantes |
| Matrícula rechazada | WARN | Estudiante, periodo o sección sin vacantes |
| Matrícula anulada o confirmada | INFO | Identificador de matrícula |
| Nota registrada | INFO | Matrícula, curso, periodo y calificación |
| Nota rechazada | WARN | Matrícula, curso, periodo y valor inválido |
| Asistencia registrada | INFO | Matrícula, fecha y estado |
| Asistencia rechazada | WARN | Matrícula y estado inválido |
| Alerta generada | INFO | Matrícula, tipo, promedio o faltas |
| Usuario creado | INFO | Identificador, correo y rol |
| Error no controlado | ERROR | Traza completa |

No se registran contraseñas, hashes ni datos sensibles.

---

## 4. Salud y métricas con Actuator

### 4.1 Dependencia y configuración

Se agrega `spring-boot-starter-actuator` y se exponen únicamente los endpoints necesarios:

```properties
management.endpoints.web.exposure.include=health,info,metrics
management.endpoint.health.show-details=when_authorized
management.endpoint.health.probes.enabled=true
```

### 4.2 Endpoints

| Endpoint | Acceso | Descripción |
|---|---|---|
| `/actuator/health` | Público | Estado general; los detalles de base de datos y disco se muestran al ADMIN. |
| `/actuator/health/liveness` | Público | Indicador de vida del proceso. |
| `/actuator/health/readiness` | Público | Indicador de disponibilidad. |
| `/actuator/info` | Administrador | Nombre, descripción y versión de la aplicación. |
| `/actuator/metrics` | Administrador | Métricas JVM, HTTP, HikariCP y sistema. |

Las métricas detalladas se restringen al rol `ADMINISTRADOR`; la salud se deja pública para sondas de monitoreo externo y verificaciones automáticas.

### 4.3 Métricas clave disponibles

- `jvm.memory.used`, `jvm.memory.max`, `jvm.gc.pause`
- `system.cpu.usage`, `system.load.average.1m`
- `http.server.requests` (conteo, tiempo y errores por endpoint)
- `hikaricp.connections.active`, `hikaricp.connections.pending`, `hikaricp.connections.timeout`
- `process.uptime`
- Estado de la base de datos en `health.db`

---

## 5. KPIs y umbrales

| KPI | Fórmula / fuente | Objetivo | Alerta |
|---|---|---|---|
| Disponibilidad | `health` exitoso / total | ≥ 99 % en horario académico | 2 fallos consecutivos |
| Latencia p95 | `http.server.requests` | < 2 s en consultas y < 5 s en boletas | > 3 s sostenido 5 min |
| Tasa de errores HTTP 5xx | `http.server.requests` | < 1 % | > 2 % en 5 min |
| Conexiones activas HikariCP | `hikaricp.connections.active` | < 80 % del pool | ≥ 90 % |
| Conexiones pendientes | `hikaricp.connections.pending` | 0 | > 0 por 1 min |
| Heap JVM usado | `jvm.memory.used` | < 80 % del máximo | ≥ 90 % |
| Uptime | `process.uptime` | Continuo | Reinicio inesperado |
| Alertas activas | `alerta_temprana` | Revisión diaria | Crecimiento anómalo |
| Backups exitosos | `logs/backup.log` | 1 diario | 1 fallo o ausencia > 24 h |

---

## 6. Herramientas

| Herramienta | Uso |
|---|---|
| SLF4J + Logback | Registro estructurado y rotación de logs. |
| Spring Boot Actuator | Salud, métricas e información de la aplicación. |
| HikariCP | Pool de conexiones y métricas de base de datos. |
| `scripts/health_check.sh` | Verificación periódica de `/actuator/health`. |
| `curl` / navegador | Consulta manual de endpoints. |
| PostgreSQL (`pg_stat_activity`, `pg_stat_statements`) | Diagnóstico de consultas lentas. |
| Prometheus + Grafana (futuro) | Dashboards y alertas centralizadas. |

---

## 7. Procedimientos

### 7.1 Revisión diaria

1. Verificar `GET /actuator/health` y que `db` esté en `UP`.
2. Revisar `logs/app.log` en busca de `ERROR` y `WARN` repetitivos.
3. Confirmar que el backup diario se generó y que `logs/backup.log` no reporta errores.
4. Revisar el número de alertas activas y su evolución.

### 7.2 Respuesta ante incidentes

| Síntoma | Acción |
|---|---|
| `health` en `DOWN` | Revisar conexión a PostgreSQL, credenciales y logs. |
| Aumento de latencia | Revisar `http.server.requests`, consultas lentas y pool de conexiones. |
| Errores 5xx | Revisar traza en `logs/app.log` y `GlobalExceptionHandler`. |
| Pool saturado | Aumentar `spring.datasource.hikari.maximum-pool-size` o corregir fugas. |
| Backup fallido | Ejecutar `scripts/backup_db.sh` manualmente y revisar `pg_dump`. |
| Reinicio inesperado | Revisar logs de Tomcat/JVM y consumo de memoria. |

### 7.3 Evidencia

- `logs/app.log` y archivos rotados.
- Salida de `/actuator/health` y `/actuator/metrics`.
- `logs/backup.log`.
- Reporte de pruebas y seguridad (`docs/INFORME_PRUEBAS_Y_SEGURIDAD.md`).

---

## 8. Responsabilidades

| Rol | Responsabilidad |
|---|---|
| Administrador del sistema | Revisar salud, métricas y logs; ejecutar acciones correctivas. |
| Equipo de desarrollo | Corregir errores, ajustar umbrales y mantener la configuración. |
| Responsable de base de datos | Verificar backups, restauración y rendimiento de consultas. |

---

## 9. Evolución futura

- Centralizar logs con ELK o Loki.
- Exponer métricas a Prometheus y crear dashboards en Grafana.
- Configurar alertas automáticas por correo o mensajería.
- Incorporar trazas distribuidas si el sistema crece a varios servicios.
