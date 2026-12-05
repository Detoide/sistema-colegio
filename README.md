# Sistema de Control de Seguimiento Académico y Matrículas

**Última verificación:** 2026-12-05

Aplicación web para **Prime School** que automatiza la matrícula de estudiantes, el registro de calificaciones y asistencia, la generación de boletas y la detección temprana de riesgos académicos.

## Módulos

- **Seguridad:** autenticación con sesión, contraseñas BCrypt, protección CSRF y autorización por roles.
- **Matrículas:** estudiantes, apoderados, periodos, grados, secciones, cursos y control transaccional de vacantes.
- **Registro académico:** notas por curso y periodo, cálculo de promedios y boletas.
- **Asistencia:** registro diario por sección y consulta de faltas o tardanzas.
- **Alertas tempranas:** detección de riesgo por reprobación, deserción o inasistencia.
- **Reportes:** dashboard y consultas consolidadas según el rol del usuario.
- **Administración:** usuarios, roles, periodos, grados, secciones y cursos.
- **Monitoreo:** logs con rotación, endpoints de salud y métricas protegidas con Spring Boot Actuator.
- **Mantenimiento:** respaldos de PostgreSQL, verificación de salud y revisión automática de alertas.

## Patrones de interfaz de usuario

| Patrón | Implementación |
|---|---|
| Cards | Resúmenes del dashboard, formularios y tablas dentro de tarjetas Bootstrap. |
| Breadcrumbs | Navegación contextual común en `WEB-INF/jsp/common/header.jspf`. |
| Tabs | Pestañas de secciones, grados/cursos y vacantes en Administración > Catálogos. |
| Modal | Confirmación de anulación de matrícula en el listado de matrículas. |
| Toast | Notificaciones de éxito y error para las operaciones del sistema. |

## Arquitectura

```mermaid
flowchart TB
    subgraph Presentacion["Presentación"]
        JSP[JSP + JSTL + Bootstrap 5]
    end
    subgraph Controladores["Controladores"]
        C[@Controller MVC]
    end
    subgraph Servicios["Servicios"]
        S[Interfaces XxxService]
        SI[Implementaciones XxxServiceImpl]
    end
    subgraph Persistencia["Persistencia"]
        R[Repositorios Spring Data JPA]
    end
    DB[(PostgreSQL 16\ncolegio_db)]

    JSP -->|HTTP| C
    C -->|interfaz| S
    S --> SI
    SI -->|interfaz| R
    R -->|JPA/Hibernate| DB
```

La aplicación sigue una arquitectura por capas con dependencias hacia interfaces, inyección por constructor y reglas de negocio transaccionales en los servicios.

## Flujo de matrícula

```mermaid
sequenceDiagram
    actor Admin as Administrador
    participant V as Vista JSP
    participant C as MatriculaController
    participant S as MatriculaService
    participant R as Repositorios
    participant DB as PostgreSQL

    Admin->>V: Completa formulario de matrícula
    V->>C: POST /matriculas
    C->>S: registrar(request)
    S->>R: Buscar estudiante, sección y periodo
    S->>R: Verificar matrícula vigente y vacantes
    alt Sin vacantes o matrícula duplicada
        S-->>C: ReglaNegocioException
        C-->>V: Formulario con mensaje de error
    else Datos válidos
        S->>R: Guardar matrícula y descontar vacante
        R->>DB: Transacción
        S-->>C: Matrícula registrada
        C-->>V: Redirect a /matriculas con toast de éxito
    end
```

## Tecnologías

- Java 17
- Spring Boot 3.2.12 (Web MVC, Data JPA, Security, Validation, Actuator)
- JSP, JSTL y Bootstrap 5
- PostgreSQL 16 o superior
- Maven Wrapper 3.9.9 (no requiere Maven instalado)
- Empaquetado WAR para Tomcat 10.1
- Logback y SLF4J para logs con rotación
- JUnit 5, Mockito, MockMvc y JaCoCo para pruebas y cobertura

## Requisitos

- JDK 17 o superior
- PostgreSQL 16 o superior en ejecución
- Base de datos `colegio_db`
- Maven no es necesario: el proyecto incluye Maven Wrapper (`mvnw`)

## Configuración de la base de datos

1. Crear la base de datos:

   ```sql
   CREATE DATABASE colegio_db;
   ```

2. Ejecutar el esquema y los datos de prueba:

   ```bash
   psql -U postgres -d colegio_db -f docs/schema.sql
   ```

   También se puede ejecutar desde pgAdmin u otro cliente SQL.

> **Advertencia:** `docs/schema.sql` elimina y vuelve a crear las tablas (`DROP TABLE`). No debe ejecutarse sobre una base de datos de producción.

El script crea los roles de aplicación, los usuarios de conexión de PostgreSQL y datos de prueba para iniciar sesión. Debe ejecutarse con un superusuario de PostgreSQL (por ejemplo, `postgres`), ya que crea roles y permisos. Antes de ejecutarlo, reemplaza `CAMBIAR_CLAVE_LOCAL` por una contraseña local y define `DB_PASSWORD` con ese mismo valor. La aplicación se conecta con el rol `usr_admin`.

## Variables de configuración

Las variables se pueden definir en el entorno o en la configuración de ejecución. `DB_PASSWORD` es obligatoria y no debe guardarse en el repositorio.

| Variable | Valor por defecto | Descripción |
|---|---|---|
| `DB_URL` | `jdbc:postgresql://localhost:5432/colegio_db` | URL JDBC de PostgreSQL |
| `DB_USER` | `usr_admin` | Usuario de conexión |
| `DB_PASSWORD` | Sin valor | Contraseña de conexión (obligatoria) |
| `SERVER_PORT` | `8080` | Puerto HTTP de la aplicación |
| `UMBRAL_NOTA` | `11` | Nota mínima para considerar riesgo de reprobación |
| `FALTAS_ALERTA` | `3` | Cantidad de faltas que genera una alerta |

> `DB_PASSWORD` no tiene valor por defecto; debe definirse antes de iniciar la aplicación o ejecutar las pruebas.

## Ejecución local

Con PostgreSQL en ejecución y el esquema aplicado, usar el Maven Wrapper incluido (no hace falta instalar Maven):

```powershell
.\mvnw.cmd spring-boot:run
```

En macOS/Linux:

```bash
./mvnw spring-boot:run
```

Si el archivo no tiene permisos de ejecución en macOS/Linux: `chmod +x mvnw`.

La aplicación queda disponible en:

```text
http://localhost:8080
```

En IntelliJ IDEA se puede abrir `MatriculaApplication.java` y usar el botón verde. El proyecto incluye la configuración `.run/MatriculaApplication.run.xml`, que agrega las dependencias `provided` (Tomcat y Jasper) al classpath, por lo que no es necesario ejecutar `spring-boot:run` ni abrir la ventana Maven. Si se crea una configuración propia, activar **Add dependencies with "provided" scope to classpath** y definir la variable de entorno `DB_PASSWORD`.

## Cuentas de acceso

### Usuarios de la aplicación

| Rol | Correo |
|---|---|
| Administrador | `admin@colegio.test` |
| Docente | `docente@colegio.test` |
| Directivo | `directivo@colegio.test` |
| Apoderado | `apoderado@correo.test` |

Las contraseñas de las cuentas semilla se almacenan como hashes BCrypt en `docs/schema.sql`; no se documentan en este repositorio.

### Cuenta de conexión a PostgreSQL

La aplicación se conecta con el rol `usr_admin`, creado por `docs/schema.sql`. La contraseña se define al preparar la base de datos y se pasa a la aplicación mediante `DB_PASSWORD`.

La contraseña de `usr_admin` no es la del superusuario `postgres`: ese usuario solo se utiliza para ejecutar el esquema. Si la base de datos ya existe, cambia la contraseña con `ALTER ROLE usr_admin PASSWORD '...'` y actualiza `DB_PASSWORD`. Las credenciales de conexión se pueden sobrescribir con las variables `DB_USER` y `DB_PASSWORD`.

## Rutas principales

| Ruta | Descripción |
|---|---|
| `/login` | Inicio de sesión |
| `/` | Dashboard |
| `/matriculas` | Listado y gestión de matrículas |
| `/vacantes` | Consulta de vacantes por sección |
| `/estudiantes` | Gestión de estudiantes |
| `/apoderados` | Gestión de apoderados |
| `/registro-academico` | Registro de notas y asistencia |
| `/boletas` | Consulta y generación de boletas |
| `/alertas` | Alertas tempranas |
| `/admin/usuarios` | Administración de usuarios |
| `/admin/periodos` | Administración de periodos |
| `/admin/catalogos` | Grados, secciones y cursos |

## Pruebas

```powershell
.\mvnw.cmd test
```

En macOS/Linux:

```bash
./mvnw test
```

La suite incluye pruebas unitarias con Mockito y pruebas de integración con `@SpringBootTest` y MockMvc. Las pruebas de integración utilizan la base de datos configurada con los datos semilla de `docs/schema.sql`; PostgreSQL debe estar en ejecución y `DB_PASSWORD` debe estar definida antes de lanzarlas.

Resultado actual: **63 pruebas, 0 fallos**. La cobertura de la capa de servicios es **75.5 % de líneas** y **73.1 % de instrucciones**. El reporte se genera en:

```text
target/site/jacoco/index.html
```

Detalle de casos y controles de seguridad: `docs/INFORME_PRUEBAS_Y_SEGURIDAD.md`.

El backup/restauración se verificó el **2026-12-05**: dump de 47 KB restaurado en una base temporal, con conteos y valores de secuencias coincidentes.

Para generar la documentación Javadoc:

```powershell
.\mvnw.cmd javadoc:javadoc
```

La salida se genera en `docs/javadoc/`.

## Build y despliegue

Generar el WAR:

```powershell
.\mvnw.cmd clean package
```

En macOS/Linux:

```bash
./mvnw clean package
```

El archivo se genera en:

```text
target/sistema-matricula.war
```

Para desplegarlo, copiarlo en el directorio `webapps` de Tomcat 10.1 y configurar las variables de conexión a PostgreSQL. El contexto queda disponible en `http://<servidor>:8080/sistema-matricula/`.

El procedimiento completo, la configuración de variables en Tomcat, la verificación posterior, el rollback y los respaldos están en `docs/PLAN_DESPLIEGUE.md`.

## Estructura del proyecto

```text
mvnw, mvnw.cmd      Maven Wrapper
.mvn/               Configuración del wrapper
.run/               Configuración de ejecución de IntelliJ

src/main/java/com/primeschool/matricula/
├── config/          Configuración de seguridad, scheduling y web
├── web/             Controladores MVC
├── scheduler/       Tareas programadas de alertas
├── service/         Interfaces de negocio
│   └── impl/        Implementaciones de servicios
├── repository/      Repositorios Spring Data JPA
├── model/           Entidades y enumeraciones
├── dto/             Objetos de transferencia y validaciones
├── security/        Autenticación, sesión y eventos de login
└── exception/       Excepciones y manejo global de errores

src/main/resources/
├── application.properties
├── logback-spring.xml
└── static/          CSS e imágenes

src/main/webapp/WEB-INF/jsp/
└── Vistas JSP

src/test/java/com/primeschool/matricula/
├── service/         Pruebas de integración
├── service/impl/    Pruebas unitarias con Mockito
├── scheduler/       Pruebas del scheduler
└── web/             Pruebas de seguridad y acceso

scripts/             Respaldos, restauración, salud y cron
docs/                Planes, informe de pruebas y esquema
logs/                Logs de la aplicación (no versionado)
backups/             Respaldos de PostgreSQL (no versionado)
```

## Principios SOLID aplicados

| Principio | Aplicación |
|---|---|
| Responsabilidad única | Controladores, servicios, repositorios y vistas tienen responsabilidades separadas. |
| Abierto/cerrado | Los módulos exponen interfaces de servicio y se pueden extender con nuevas implementaciones o reglas sin modificar los controladores. |
| Sustitución de Liskov | Las implementaciones `XxxServiceImpl` respetan los contratos de `XxxService`. |
| Segregación de interfaces | Cada módulo define una interfaz de servicio acotada a sus operaciones. |
| Inversión de dependencias | Controladores y servicios dependen de interfaces; la inyección es por constructor. |

## Documentación adicional

- `docs/plan_de_implementacion.md`: alcance, arquitectura, requerimientos y plan del proyecto.
- `docs/INFORME_PRUEBAS_Y_SEGURIDAD.md`: casos de prueba, cobertura y controles de seguridad.
- `docs/PLAN_DESPLIEGUE.md`: compilación, configuración de Tomcat, despliegue, rollback y respaldos.
- `docs/PLAN_MONITOREO.md`: KPIs, logs, salud, métricas y umbrales.
- `docs/PLAN_MANTENIMIENTO.md`: mantenimiento preventivo/correctivo, cron jobs y política de respaldos.
- `docs/GUION_SUSTENTACION.md`: guion de 10 minutos, demo, preguntas y checklist.
- `docs/schema.sql`: esquema de la base de datos, datos de prueba y permisos de PostgreSQL.
- `scripts/`: respaldos, restauración, verificación de salud y ejemplo de crontab.
- `docs/javadoc/`: documentación técnica generada con Maven.

## Referencias

- Spring Boot 3.2 Reference. https://docs.spring.io/spring-boot/docs/3.2.x/reference/html/
- Spring Security Reference. https://docs.spring.io/spring-security/reference/
- PostgreSQL 16 Documentation. https://www.postgresql.org/docs/16/
- Apache Tomcat 10.1 Documentation. https://tomcat.apache.org/tomcat-10.1-doc/
- OWASP Top 10. https://owasp.org/www-project-top-ten/
- JUnit 5 User Guide. https://junit.org/junit5/docs/current/user-guide/
