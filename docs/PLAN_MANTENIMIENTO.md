# Plan de Mantenimiento

**Proyecto:** Sistema de Control de Seguimiento Académico y Matrículas — Prime School
**Curso:** SI53 — Proyecto Final
**Versión:** 1.0
**Fecha:** Diciembre de 2026

---

## 1. Objetivo

Establecer las prácticas de mantenimiento preventivo, correctivo, adaptativo y perfectivo del sistema, incluyendo la automatización de backups, la verificación de salud, la revisión periódica de alertas y los procedimientos de recuperación.

---

## 2. Alcance

| Elemento | Mantenimiento |
|---|---|
| Aplicación Spring Boot (WAR) | Actualizaciones, corrección de errores y mejoras |
| PostgreSQL `colegio_db` | Backups, restauración, índices y limpieza |
| Scripts operativos | Backup, restauración y health check |
| Tareas programadas | Cron jobs y `@Scheduled` de alertas |
| Documentación | Actualización de planes y manuales |

---

## 3. Tipos de mantenimiento

| Tipo | Descripción | Ejemplos |
|---|---|---|
| Preventivo | Evita fallos antes de que ocurran. | Backups diarios, revisión de logs, actualización de dependencias. |
| Correctivo | Corrige fallos detectados. | Corrección de errores 5xx, ajuste de consultas lentas. |
| Adaptativo | Adapta el sistema a cambios del entorno. | Actualización de PostgreSQL, Tomcat o Java. |
| Perfectivo | Mejora funcionalidad o rendimiento. | Nuevos reportes, optimización de consultas, mejoras de UI. |

---

## 4. Calendario de mantenimiento

| Frecuencia | Actividad | Responsable |
|---|---|---|
| Diario (02:00) | Backup automático de PostgreSQL. | Cron / Programador de tareas |
| Cada 15 minutos | Verificación de salud de la aplicación. | Cron / Programador de tareas |
| Diario (02:00) | Revisión automática de alertas tempranas. | `AlertaScheduler` |
| Semanal | Revisión de logs `ERROR`/`WARN` y métricas. | Administrador |
| Mensual | Prueba de restauración en entorno de pruebas. | Responsable de BD |
| Trimestral | Actualización de dependencias y parches de seguridad. | Equipo de desarrollo |
| Semestral | Revisión de capacidad, índices y rendimiento. | Equipo de desarrollo y BD |

---

## 5. Política de backups

### 5.1 Frecuencia y retención

- **Frecuencia:** diaria a las 02:00 AM.
- **Formato:** `pg_dump` en formato custom (`-Fc`), comprimido.
- **Nombre:** `colegio_db_YYYYMMDD_HHMMSS.dump`.
- **Ubicación:** `backups/` (fuera del repositorio Git).
- **Retención:** 7 días; los archivos más antiguos se eliminan automáticamente.
- **Log:** `logs/backup.log`.

### 5.2 RTO y RPO

| Indicador | Valor objetivo | Justificación |
|---|---|---|
| **RPO** (pérdida máxima de datos) | 24 horas | Backup diario. |
| **RTO** (tiempo máximo de recuperación) | 4 horas | Restauración desde dump y reinicio del WAR. |

### 5.3 Prueba de restauración

Procedimiento:

1. Crear una base temporal `colegio_db_restore_test`.
2. Ejecutar `pg_restore` con el backup más reciente.
3. Validar conteos de tablas principales (`matricula`, `nota`, `asistencia`, `alerta_temprana`).
4. Eliminar la base temporal.
5. Registrar el resultado en `logs/restore.log`.

**Última prueba ejecutada (2026-12-05):**

| Elemento | Resultado |
|---|---|
| Backup | `backups/colegio_db_20261205_132142.dump` (47,453 bytes) |
| Validación | `pg_restore -l`: 144 entradas, 12 tablas y 12 secuencias |
| Restauración | Exitosa en `colegio_db_restore_test` |
| Conteos | Coinciden en las 12 tablas, de `rol` a `alerta_temprana` |
| Secuencias | `last_value` coincide en las 12 secuencias |
| Limpieza | Base temporal eliminada al finalizar |

---

## 6. Scripts operativos

### 6.1 Backup (`scripts/backup_db.sh` / `scripts/backup_db.bat`)

Variables de entorno:

| Variable | Valor por defecto |
|---|---|
| `DB_HOST` | `localhost` |
| `DB_PORT` | `5432` |
| `DB_NAME` | `colegio_db` |
| `DB_USER` | `usr_admin` |
| `DB_PASSWORD` | Obligatoria |
| `BACKUP_DIR` | `backups/` |
| `RETENTION_DAYS` | `7` |

Ejecución:

```bash
export DB_PASSWORD='...'
./scripts/backup_db.sh
```

```bat
set DB_PASSWORD=...
scripts\backup_db.bat
```

> El rol `usr_admin` necesita `SELECT` sobre las secuencias para que `pg_dump` respalde sus valores. `docs/schema.sql` incluye ese permiso; si la base ya existía, aplicarlo una vez como superusuario: `GRANT SELECT, USAGE ON ALL SEQUENCES IN SCHEMA public TO rol_admin;`.

### 6.2 Restauración (`scripts/restore_db.sh`)

```bash
export DB_PASSWORD='...'
./scripts/restore_db.sh backups/colegio_db_20261205_020000.dump
```

Para automatización sin confirmación: `FORCE=1 ./scripts/restore_db.sh <archivo>`.

> **Advertencia:** `pg_restore --clean --if-exists` elimina y recrea los objetos de la base de datos destino.

### 6.3 Health check (`scripts/health_check.sh`)

```bash
./scripts/health_check.sh
```

Consulta `http://localhost:8080/actuator/health` y registra el resultado en `logs/health.log`.

---

## 7. Cron jobs

El archivo `scripts/crontab.example` define:

```cron
0 2 * * * /opt/sistema-matricula/scripts/backup_db.sh >> /opt/sistema-matricula/logs/cron.log 2>&1
*/15 * * * * /opt/sistema-matricula/scripts/health_check.sh >> /opt/sistema-matricula/logs/health.log 2>&1
```

Instalación en Linux:

```bash
crontab scripts/crontab.example
crontab -l
```

En Windows se puede usar el **Programador de tareas** con las mismas frecuencias, ejecutando `scripts\backup_db.bat` y un script de health check equivalente.

---

## 8. Tarea programada en Java

`AlertaScheduler` ejecuta `AlertaService.reevaluarAlertas()` con la expresión cron configurable:

```properties
app.alertas.scheduler.enabled=true
app.alertas.scheduler.cron=0 0 2 * * *
```

La tarea:

- Recorre las matrículas en estado `PENDIENTE` o `CONFIRMADA`.
- Evalúa inasistencia y riesgo académico por periodo.
- No duplica alertas activas del mismo tipo.
- Registra el resultado en `logs/app.log`.

---

## 9. Procedimientos de mantenimiento correctivo

1. Detectar el incidente (health check, logs o reporte de usuario).
2. Revisar `logs/app.log`, `logs/health.log` y métricas de Actuator.
3. Identificar la causa y aplicar la corrección.
4. Ejecutar pruebas: `.\mvnw.cmd test`.
5. Generar el WAR: `.\mvnw.cmd clean package`.
6. Desplegar en Tomcat y verificar `/actuator/health`.
7. Registrar la incidencia y la solución.

---

## 10. Seguridad operativa

- Los backups contienen datos sensibles: restringir permisos de `backups/`.
- No versionar `backups/`, `logs/` ni archivos `.env`.
- Rotar la contraseña de `usr_admin` si se sospecha exposición.
- Mantener `DB_PASSWORD` fuera del repositorio y del archivo de configuración de IntelliJ.
- Aplicar actualizaciones de seguridad de Spring Boot, PostgreSQL y Tomcat.

---

## 11. Responsabilidades

| Rol | Responsabilidad |
|---|---|
| Administrador del sistema | Ejecutar backups, revisar health checks y logs. |
| Responsable de base de datos | Validar backups, restauraciones e índices. |
| Equipo de desarrollo | Corregir defectos, actualizar dependencias y documentar cambios. |

---

## 12. Evidencia

- `scripts/backup_db.sh`, `scripts/backup_db.bat`, `scripts/restore_db.sh`, `scripts/health_check.sh`, `scripts/crontab.example`.
- `logs/backup.log`, `logs/restore.log`, `logs/health.log`, `logs/app.log`.
- `AlertaScheduler` y `AlertaService.reevaluarAlertas()`.
- `docs/PLAN_MONITOREO.md` y `docs/PLAN_DESPLIEGUE.md`.
