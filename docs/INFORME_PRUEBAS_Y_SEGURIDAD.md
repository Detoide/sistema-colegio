# Informe de Pruebas de Software y Seguridad

**Proyecto:** Sistema de Control de Seguimiento Académico y Matrículas — Prime School
**Curso:** SI53 — Proyecto Final
**Versión:** 1.0
**Fecha:** Diciembre de 2026

---

## 1. Objetivo

Documentar las pruebas de software y seguridad ejecutadas sobre el sistema, las herramientas utilizadas, los resultados obtenidos, las observaciones levantadas y las acciones correctivas aplicadas.

---

## 2. Alcance

| Módulo | Qué se prueba |
|---|---|
| Matrículas | Control de vacantes, matrícula duplicada, anulación y confirmación. |
| Registro académico | Rango de notas, cálculo de promedios, registro de asistencia. |
| Alertas tempranas | Generación por nota baja o faltas, no duplicación, reevaluación automática. |
| Seguridad | Autenticación, autorización por roles, CSRF, BCrypt y protección de rutas. |
| Administración | Creación de usuarios, roles permitidos, normalización de correo. |
| Monitoreo | Endpoints de salud y métricas, acceso restringido. |

---

## 3. Herramientas

| Herramienta | Uso |
|---|---|
| JUnit 5 | Ejecución de pruebas unitarias y de integración. |
| Mockito | Simulación de repositorios y servicios en pruebas unitarias. |
| AssertJ | Aserciones legibles. |
| Spring Boot Test | Contexto de aplicación y pruebas de integración. |
| MockMvc | Pruebas de controladores y seguridad HTTP. |
| Spring Security Test | Usuarios autenticados (`@WithUserDetails`) y CSRF (`csrf()`). |
| JaCoCo | Cobertura de código. |
| PostgreSQL 16 | Base de datos de integración con datos semilla. |
| Maven Wrapper | Ejecución reproducible de las pruebas. |

---

## 4. Inventario de pruebas

| Clase | Tipo | Casos | Resultado |
|---|---|---|---|
| `MatriculaServiceImplTest` | Unitaria (Mockito) | 7 | 7/7 correctos |
| `NotaServiceImplTest` | Unitaria (Mockito) | 5 | 5/5 correctos |
| `AsistenciaServiceImplTest` | Unitaria (Mockito) | 4 | 4/4 correctos |
| `AlertaServiceImplTest` | Unitaria (Mockito) | 7 | 7/7 correctos |
| `UsuarioServiceImplTest` | Unitaria (Mockito) | 5 | 5/5 correctos |
| `AlertaSchedulerTest` | Unitaria (Mockito) | 2 | 2/2 correctos |
| `AdminServiceIntegrationTest` | Integración | 6 | 6/6 correctos |
| `MatriculaServiceIntegrationTest` | Integración | 5 | 5/5 correctos |
| `RegistroAcademicoIntegrationTest` | Integración | 4 | 4/4 correctos |
| `SeguimientoAcademicoIntegrationTest` | Integración | 7 | 7/7 correctos |
| `SecurityAccessIntegrationTest` | Integración + seguridad | 11 | 11/11 correctos |
| **Total** | | **63** | **63/63 correctos** |

---

## 5. Casos de prueba unitarios

| ID | Caso | Resultado esperado | Resultado |
|---|---|---|---|
| UT-01 | Registrar matrícula con vacante disponible | Matrícula `PENDIENTE`, vacante descontada | Correcto |
| UT-02 | Registrar matrícula sin vacantes | `ReglaNegocioException` | Correcto |
| UT-03 | Registrar matrícula duplicada vigente | `ReglaNegocioException` | Correcto |
| UT-04 | Registrar matrícula en periodo no anual | `ReglaNegocioException` | Correcto |
| UT-05 | Anular matrícula | Estado `ANULADA` y vacante liberada | Correcto |
| UT-06 | Confirmar matrícula pendiente | Estado `CONFIRMADA` | Correcto |
| UT-07 | Confirmar matrícula no pendiente | `ReglaNegocioException` | Correcto |
| UT-08 | Guardar nota fuera de rango | `ReglaNegocioException` | Correcto |
| UT-09 | Guardar nota válida | Nota persistida y alerta evaluada | Correcto |
| UT-10 | Registrar nota sin rol docente | `ReglaNegocioException` | Correcto |
| UT-11 | Calcular promedio | Redondeo a dos decimales | Correcto |
| UT-12 | Calcular promedio sin notas | `null` | Correcto |
| UT-13 | Guardar asistencia válida | Asistencia persistida y alerta evaluada | Correcto |
| UT-14 | Estado de asistencia inválido | `ReglaNegocioException` | Correcto |
| UT-15 | Registrar asistencia sin rol docente | `ReglaNegocioException` | Correcto |
| UT-16 | Resumen de asistencia | Conteo por estado | Correcto |
| UT-17 | Promedio bajo genera alerta | Alerta `REPROBACION` | Correcto |
| UT-18 | Promedio sobre umbral | Sin alerta | Correcto |
| UT-19 | Alerta de reprobación ya activa | No duplica | Correcto |
| UT-20 | Faltas en umbral generan alerta | Alerta `INASISTENCIA` | Correcto |
| UT-21 | Faltas bajo umbral | Sin alerta | Correcto |
| UT-22 | Reevaluación de alertas | Recorre matrículas y periodos | Correcto |
| UT-23 | Reevaluación sin matrículas | No consulta periodos | Correcto |
| UT-24 | Crear usuario con correo normalizado | Correo en minúsculas y hash BCrypt | Correcto |
| UT-25 | Crear usuario con correo duplicado | `ReglaNegocioException` | Correcto |
| UT-26 | Crear usuario con rol no permitido | `ReglaNegocioException` | Correcto |
| UT-27 | No administrador crea administrador | `AccessDeniedException` | Correcto |
| UT-28 | Administrador crea administrador | Usuario creado | Correcto |
| UT-29 | Scheduler ejecuta reevaluación | Servicio invocado | Correcto |
| UT-30 | Scheduler no propaga errores | Excepción contenida y registrada | Correcto |

---

## 6. Casos de prueba de integración

| ID | Caso | Resultado |
|---|---|---|
| IT-01 | Crear usuario docente y validar hash BCrypt | Correcto |
| IT-02 | Rechazar rol apoderado en formulario de usuarios | Correcto |
| IT-03 | Rechazar correo duplicado | Correcto |
| IT-04 | Directivo no puede crear administrador | Correcto |
| IT-05 | Administrador puede crear administrador | Correcto |
| IT-06 | Crear sección con vacantes y validar reglas | Correcto |
| IT-07 | Registrar matrícula y descontar vacante | Correcto |
| IT-08 | Rechazar matrícula duplicada | Correcto |
| IT-09 | Anular matrícula y liberar vacante | Correcto |
| IT-10 | Rechazar sección sin vacantes | Correcto |
| IT-11 | Registrar nota válida y recalcular promedio | Correcto |
| IT-12 | Rechazar nota fuera de rango | Correcto |
| IT-13 | Registrar asistencia y actualizar estados | Correcto |
| IT-14 | Generar alerta por nota baja | Correcto |
| IT-15 | No duplicar alerta activa | Correcto |
| IT-16 | Generar alerta por faltas | Correcto |
| IT-17 | Login requerido para rutas protegidas | Correcto |
| IT-18 | Docente accede a notas y asistencia, no a administración | Correcto |
| IT-19 | Apoderado accede a consultas de sus hijos | Correcto |
| IT-20 | Directivo accede a administración y consultas | Correcto |
| IT-21 | Administrador accede a gestión de usuarios | Correcto |
| IT-22 | Validación de longitud de sección | Correcto |
| IT-23 | Validación de código de estudiante | Correcto |
| IT-24 | Formularios POST exigen CSRF | Correcto |
| IT-25 | `/actuator/health` es público | Correcto |
| IT-26 | `/actuator/metrics` exige autenticación | Correcto |
| IT-27 | Docente no accede a métricas detalladas | Correcto |
| IT-28 | Administrador accede a métricas e info | Correcto |

---

## 7. Resultados de ejecución

Comando:

```powershell
$env:DB_PASSWORD="***"
.\mvnw.cmd test
```

Resumen:

```text
Tests run: 63, Failures: 0, Errors: 0, Skipped: 0
```

Cobertura JaCoCo:

| Métrica | Total del proyecto | Capa de servicios |
|---|---|---|
| Instrucciones | 66.5 % | 73.1 % |
| Líneas | 68.0 % | 75.5 % |
| Ramas | 46.3 % | — |

La capa de servicios supera el objetivo de 70 % definido en el plan de implementación.

Evidencia:

- `target/surefire-reports/`
- `target/site/jacoco/index.html`
- `target/site/jacoco/jacoco.csv`

### 7.1 Prueba de respaldo y restauración

| Elemento | Resultado |
|---|---|
| Backup generado | `backups/colegio_db_20261205_132142.dump` (47,453 bytes) |
| Validación del dump | `pg_restore -l`: 144 entradas, 12 tablas y 12 secuencias |
| Restauración | Exitosa en `colegio_db_restore_test` |
| Conteos comparados | Coinciden en las 12 tablas (`rol` a `alerta_temprana`) |
| Secuencias | `last_value` coincide en las 12 secuencias |
| Limpieza | Base temporal eliminada |

Procedimiento usado: `scripts/backup_db.sh` y `scripts/restore_db.sh`; evidencias en `logs/backup.log` y `logs/restore.log`.

---

## 8. Pruebas y controles de seguridad

| Control | Implementación | Evidencia |
|---|---|---|
| Contraseñas cifradas | `BCryptPasswordEncoder` | `SecurityConfig`, `UsuarioServiceImplTest` |
| Protección CSRF | Spring Security + token en formularios | `SecurityAccessIntegrationTest` |
| Autorización por roles | `hasRole` / `hasAnyRole` y validaciones de servicio | `SecurityConfig`, pruebas de acceso |
| Prevención de SQL Injection | Spring Data JPA con consultas parametrizadas (`@Param`) | Repositorios y `NotaRepository` |
| Prevención de XSS | `<c:out>` en JSP y escape de salida | Vistas JSP |
| Gestión de sesión | Sesión de 30 minutos y cierre de sesión | `application.properties`, `SecurityConfig` |
| Errores seguros | `GlobalExceptionHandler` sin trazas al usuario | `GlobalExceptionHandler` |
| Credenciales externalizadas | `DB_PASSWORD` por variable de entorno | `application.properties` |
| Métricas protegidas | `/actuator/health` público; `/actuator/**` solo ADMIN | `SecurityConfig`, pruebas IT-25 a IT-28 |
| Registro de eventos | Logs de login, matrícula, nota, asistencia y alertas | `logback-spring.xml`, servicios |
| Datos sensibles en logs | No se registran contraseñas ni hashes | Revisión de logs |

---

## 9. Revisión OWASP Top 10

| Riesgo | Estado | Mitigación |
|---|---|---|
| A01 Broken Access Control | Mitigado | RBAC en `SecurityConfig` y validaciones de servicio. |
| A02 Cryptographic Failures | Mitigado | BCrypt para contraseñas; HTTPS recomendado en producción. |
| A03 Injection | Mitigado | JPA con parámetros enlazados; sin SQL concatenado. |
| A04 Insecure Design | Mitigado | Reglas de negocio transaccionales y control de vacantes. |
| A05 Security Misconfiguration | Mitigado | Actuator restringido, errores controlados, credenciales por entorno. |
| A06 Vulnerable Components | En revisión | Dependencias gestionadas por Spring Boot; actualizar periódicamente. |
| A07 Identification Failures | Mitigado | Sesión, BCrypt, bloqueo por credenciales inválidas vía Spring Security. |
| A08 Data Integrity Failures | Mitigado | Validaciones y restricciones de base de datos. |
| A09 Logging Failures | Mitigado | Logs estructurados y eventos críticos registrados. |
| A10 SSRF | No aplica | La aplicación no realiza peticiones a URLs externas. |

---

## 10. Observaciones y acciones correctivas

| Observación | Acción |
|---|---|
| El archivo `.run/MatriculaApplication.run.xml` contenía `DB_PASSWORD` en texto plano en el working tree. | Se eliminó la credencial del archivo local; se documenta el uso de variables de entorno. No estaba en el historial de Git, por lo que no requiere rotación. |
| Las métricas de Actuator estaban sin restricción explícita. | Se configuró `/actuator/health` público y `/actuator/**` solo para ADMIN. |
| No existían pruebas unitarias con Mockito. | Se agregaron 30 pruebas unitarias y se mantuvieron las 33 de integración. |
| La cobertura no se medía. | Se agregó JaCoCo y se verificó 75.5 % de líneas en servicios. |
| Los logs no tenían rotación ni niveles configurados. | Se agregó `logback-spring.xml` con consola, archivo y rotación. |
| El backup falló porque `usr_admin` no tenía `SELECT` sobre las secuencias. | Se agregó `GRANT SELECT, USAGE ON ALL SEQUENCES` en `docs/schema.sql`, se aplicó a la base y se verificó backup/restauración el 2026-12-05. |

---

## 11. Conclusiones

- Las 63 pruebas se ejecutan sin fallos.
- La capa de servicios supera el 70 % de cobertura de líneas.
- Los controles de seguridad principales están implementados y probados.
- Se documentaron las observaciones y se aplicaron las correcciones correspondientes.
- Queda como recomendación para producción habilitar HTTPS y revisar periódicamente las dependencias.

---

## 12. Referencias

- Spring Boot Reference Documentation. https://docs.spring.io/spring-boot/docs/3.2.x/reference/html/
- Spring Security Reference. https://docs.spring.io/spring-security/reference/
- JUnit 5 User Guide. https://junit.org/junit5/docs/current/user-guide/
- Mockito Documentation. https://site.mockito.org/
- OWASP Top 10. https://owasp.org/www-project-top-ten/
- JaCoCo Documentation. https://www.jacoco.org/jacoco/trunk/doc/
