# Plan de Despliegue

**Proyecto:** Sistema de Control de Seguimiento Académico y Matrículas — Prime School
**Curso:** SI53 — Proyecto Final
**Versión:** 1.0
**Fecha:** Diciembre de 2026

---

## 1. Objetivo

Definir el procedimiento reproducible para compilar, configurar, desplegar, verificar y revertir el sistema en un entorno de producción o de sustentación, utilizando Maven, Tomcat 10.1 y PostgreSQL 16.

---

## 2. Alcance y arquitectura de despliegue

El sistema se empaqueta como un archivo **WAR** y se despliega en **Tomcat 10.1**. La base de datos PostgreSQL se ejecuta en el mismo servidor o en un servidor dedicado. No se utilizan contenedores Docker en esta versión.

```mermaid
flowchart LR
    U[Usuario web] -->|HTTPS 443| T[Tomcat 10.1]
    T -->|WAR sistema-matricula| A[Aplicación Spring Boot]
    A -->|JDBC 5432| P[(PostgreSQL 16\ncolegio_db)]
    A -->|logs| L[logs/app.log]
    A -->|Actuator| M[/actuator/health\n/actuator/metrics/]
    S[Scripts de respaldo] -->|pg_dump| P
```

| Componente | Versión mínima | Observación |
|---|---|---|
| JDK | 17 | Requerido por Spring Boot 3.2 y por la compilación del WAR. |
| Maven Wrapper | 3.9.9 | Incluido en el repositorio; no requiere Maven instalado. |
| Tomcat | 10.1 | Compatible con Jakarta EE 10 y JSP 3.1. |
| PostgreSQL | 16 | Base `colegio_db` con el esquema de `docs/schema.sql`. |
| Navegador | Chrome, Edge o Firefox actualizado | Interfaz Bootstrap 5. |

---

## 3. Requisitos previos

1. JDK 17 instalado y `JAVA_HOME` configurado.
2. Tomcat 10.1 instalado y con permisos de escritura en `webapps` y `logs`.
3. PostgreSQL 16 en ejecución.
4. Base `colegio_db` creada y esquema aplicado.
5. Variables de entorno de conexión definidas en el servidor.
6. Puerto 8080 (o el configurado) habilitado; en producción se recomienda publicar únicamente por HTTPS.

Verificación rápida:

```powershell
java -version
.\mvnw.cmd -version
psql --version
```

---

## 4. Preparación de la base de datos

> **Advertencia:** `docs/schema.sql` ejecuta `DROP TABLE` y vuelve a crear el esquema. No debe ejecutarse sobre una base con datos reales.

Para un entorno nuevo:

```powershell
psql -U postgres -d postgres -c "CREATE DATABASE colegio_db;"
psql -U postgres -d colegio_db -f docs/schema.sql
```

Antes de ejecutar el script, reemplazar `CAMBIAR_CLAVE_LOCAL` por una contraseña segura para el rol `usr_admin`. La aplicación se conecta con `usr_admin`; el usuario `postgres` solo se usa para crear el esquema.

Verificar la conexión:

```powershell
psql -U usr_admin -d colegio_db -c "SELECT COUNT(*) FROM usuario;"
```

Para un entorno existente, no volver a ejecutar `schema.sql`; aplicar únicamente los scripts incrementales aprobados.

---

## 5. Compilación del artefacto

Desde la raíz del proyecto:

```powershell
$env:DB_PASSWORD="<contraseña>"
.\mvnw.cmd clean package
```

En Linux/macOS:

```bash
export DB_PASSWORD="<contraseña>"
./mvnw clean package
```

El comando ejecuta las pruebas y genera:

```text
target/sistema-matricula.war
```

Si se necesita compilar sin ejecutar pruebas (solo para diagnóstico, no para producción):

```powershell
.\mvnw.cmd clean package -DskipTests
```

Verificar el contenido del WAR:

```powershell
jar tf target\sistema-matricula.war | Select-String "WEB-INF/jsp|WEB-INF/classes"
```

---

## 6. Configuración de variables de entorno

La aplicación no almacena credenciales en el repositorio. Definir las variables en el entorno del servidor o en el script de arranque de Tomcat.

| Variable | Obligatoria | Valor por defecto | Descripción |
|---|---|---|---|
| `DB_URL` | No | `jdbc:postgresql://localhost:5432/colegio_db` | URL JDBC. |
| `DB_USER` | No | `usr_admin` | Usuario de conexión. |
| `DB_PASSWORD` | Sí | Sin valor | Contraseña de `usr_admin`. |
| `SERVER_PORT` | No | `8080` | Puerto HTTP de la aplicación. |
| `UMBRAL_NOTA` | No | `11` | Umbral de riesgo por nota. |
| `FALTAS_ALERTA` | No | `3` | Faltas que generan alerta. |
| `ALERTAS_SCHEDULER_ENABLED` | No | `true` | Activa la revisión automática de alertas. |
| `ALERTAS_SCHEDULER_CRON` | No | `0 0 2 * * *` | Expresión cron de la revisión. |

### Tomcat en Windows

Crear `%CATALINA_HOME%\bin\setenv.bat`:

```bat
set "DB_URL=jdbc:postgresql://localhost:5432/colegio_db"
set "DB_USER=usr_admin"
set "DB_PASSWORD=<contraseña>"
```

### Tomcat en Linux

Crear `$CATALINA_HOME/bin/setenv.sh`:

```bash
export DB_URL="jdbc:postgresql://localhost:5432/colegio_db"
export DB_USER="usr_admin"
export DB_PASSWORD="<contraseña>"
```

Asignar permisos restrictivos al archivo (`chmod 600 setenv.sh`). No versionar estos archivos.

---

## 7. Despliegue en Tomcat

1. Detener Tomcat si está en ejecución.
2. Copiar el WAR a `webapps`:

   ```powershell
   Copy-Item target\sistema-matricula.war $env:CATALINA_HOME\webapps\
   ```

3. Iniciar Tomcat:

   ```powershell
   & "$env:CATALINA_HOME\bin\startup.bat"
   ```

   En Linux/macOS:

   ```bash
   "$CATALINA_HOME/bin/startup.sh"
   ```

4. Verificar el despliegue en `logs/catalina.out` o `logs/localhost.*.log`.
5. Acceder a:

   ```text
   http://<servidor>:8080/sistema-matricula/login
   ```

El contexto de la aplicación es `sistema-matricula` porque el WAR tiene ese nombre. Si se renombra el WAR, cambia el contexto.

---

## 8. Verificación posterior al despliegue

| Verificación | Comando o acción | Resultado esperado |
|---|---|---|
| Salud pública | `GET /sistema-matricula/actuator/health` | `{"status":"UP"}` |
| Métricas protegidas | `GET /sistema-matricula/actuator/metrics` sin sesión | Redirección al login |
| Login | Ingresar con una cuenta semilla | Dashboard visible |
| Matrícula | Registrar una matrícula en una sección con vacante | Mensaje de éxito y vacante descontada |
| Notas y asistencia | Registrar nota y asistencia | Datos persistidos |
| Alertas | Registrar nota bajo el umbral | Alerta generada |
| Logs | Revisar `logs/app.log` | Eventos de inicio, login y operaciones |
| Scheduler | Revisar configuración y logs a las 02:00 | Revisión de alertas registrada |

Smoke test mínimo por rol:

1. Administrador: login, dashboard, matrícula, usuarios, catálogos.
2. Docente: login, registro académico de su sección.
3. Directivo: login, consulta de matrículas y boletas.
4. Apoderado: login, consulta de boletas y alertas de sus hijos.

---

## 9. Operación y monitoreo

- **Logs:** `logs/app.log` con rotación de 10 MB, 30 días y tope de 500 MB.
- **Salud:** `/actuator/health` para verificación automática; `/actuator/metrics` solo para ADMIN.
- **Respaldo:** programar `scripts/backup_db.sh` o `scripts/backup_db.bat` a las 02:00.
- **Verificación de salud:** programar `scripts/health_check.sh` cada 15 minutos.
- **Alertas:** el `AlertaScheduler` se ejecuta diariamente a las 02:00; puede deshabilitarse con `ALERTAS_SCHEDULER_ENABLED=false`.
- **Retención:** 7 días de respaldos por defecto; ajustar con `RETENTION_DAYS`.

Ejemplo de cron en Linux:

```cron
0 2 * * * cd /opt/sistema-matricula && DB_PASSWORD=... ./scripts/backup_db.sh
*/15 * * * * cd /opt/sistema-matricula && ./scripts/health_check.sh
```

---

## 10. Respaldo y restauración

### Respaldo manual

```bash
export DB_PASSWORD="<contraseña>"
./scripts/backup_db.sh
```

El archivo se genera en `backups/colegio_db_<fecha>.dump`.

### Restauración

```bash
export DB_PASSWORD="<contraseña>"
./scripts/restore_db.sh backups/colegio_db_<fecha>.dump
```

La restauración debe ejecutarse con la aplicación detenida. Validar después:

```bash
psql -U usr_admin -d colegio_db -c "SELECT COUNT(*) FROM matricula;"
```

---

## 11. Rollback

Si el despliegue falla:

1. Detener Tomcat.
2. Restaurar el WAR anterior desde el respaldo de la versión previa.
3. Restaurar la base de datos si el cambio incluyó migraciones incompatibles.
4. Iniciar Tomcat y verificar `/actuator/health`.
5. Revisar `logs/app.log` y `logs/catalina.out`.

Mantener al menos el WAR y el respaldo de base de datos de la versión anterior antes de cada despliegue.

---

## 12. Seguridad en producción

- Publicar la aplicación mediante HTTPS y redirigir HTTP a HTTPS.
- Cambiar las contraseñas de las cuentas semilla antes de la puesta en producción.
- Restringir `/actuator/**` a la red de administración; solo `/actuator/health` debe ser público.
- No reutilizar el usuario `postgres` para la aplicación.
- Limitar el acceso a PostgreSQL por firewall y usar contraseñas robustas.
- Revisar los logs sin exponer contraseñas ni tokens.
- Actualizar dependencias de Spring Boot y PostgreSQL de forma periódica.

---

## 13. Solución de problemas

| Síntoma | Causa probable | Acción |
|---|---|---|
| `Application failed to start` por `DB_PASSWORD` | Variable no definida en Tomcat. | Configurar `setenv.bat` o `setenv.sh` y reiniciar. |
| Error de conexión a PostgreSQL | Servicio detenido o credenciales incorrectas. | Verificar `pg_isready`, `DB_URL`, `DB_USER` y `DB_PASSWORD`. |
| Página 404 en `/sistema-matricula` | WAR no desplegado o contexto distinto. | Revisar `webapps` y `logs/catalina.out`. |
| JSP no encontrado | WAR sin `WEB-INF/jsp` o dependencia Jasper ausente. | Verificar el contenido del WAR y el classpath de Tomcat. |
| `/actuator/health` responde 401 | Regla de seguridad modificada. | Revisar `SecurityConfig` y reiniciar. |
| El scheduler no se ejecuta | Propiedad deshabilitada o zona horaria. | Revisar `ALERTAS_SCHEDULER_ENABLED` y `ALERTAS_SCHEDULER_CRON`. |
| Respaldo falla | `pg_dump` fuera del PATH, `DB_PASSWORD` vacío o `usr_admin` sin `SELECT` sobre las secuencias. | Instalar cliente PostgreSQL, definir la variable y aplicar el `GRANT` de secuencias indicado en `docs/PLAN_MANTENIMIENTO.md`. |

---

## 14. Evidencias del despliegue

- `target/sistema-matricula.war`: artefacto generado.
- `target/site/jacoco/index.html`: cobertura de pruebas.
- `logs/app.log`: logs de la aplicación.
- `docs/INFORME_PRUEBAS_Y_SEGURIDAD.md`: resultados de pruebas.
- `docs/PLAN_MONITOREO.md`: KPIs y monitoreo.
- `docs/PLAN_MANTENIMIENTO.md`: backups y mantenimiento.

---

## 15. Referencias

- Apache Tomcat 10.1 Documentation. https://tomcat.apache.org/tomcat-10.1-doc/
- Spring Boot Reference Documentation. https://docs.spring.io/spring-boot/docs/3.2.x/reference/html/
- PostgreSQL 16 Documentation. https://www.postgresql.org/docs/16/
- Maven WAR Plugin. https://maven.apache.org/plugins/maven-war-plugin/
