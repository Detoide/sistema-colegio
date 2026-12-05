# Guion de Sustentación (10 minutos)

**Proyecto:** Sistema de Control de Seguimiento Académico y Matrículas — Prime School
**Curso:** SI53 — Proyecto Final

---

## 1. Estructura y tiempos

| Tiempo | Bloque | Contenido |
|---|---|---|
| 0:00–0:30 | Saludo | Presentación del equipo y del proyecto. |
| 0:30–1:30 | Problema y objetivo | Necesidad de automatizar matrícula, notas, asistencia y alertas. |
| 1:30–3:00 | Arquitectura | Capas, MVC, SOLID, interfaces y PostgreSQL. |
| 3:00–5:30 | Demostración | Login, matrícula, nota/asistencia, alerta y boleta. |
| 5:30–7:00 | Pruebas y seguridad | 63 pruebas, JaCoCo, BCrypt, CSRF, RBAC y OWASP. |
| 7:00–8:30 | Monitoreo y mantenimiento | Logs, Actuator, scheduler, backup y restauración verificada. |
| 8:30–9:30 | Despliegue | WAR, Tomcat 10.1, variables de entorno y verificación. |
| 9:30–10:00 | Cierre | Conclusiones, limitaciones y preguntas. |

---

## 2. Guion detallado

### 0:00–0:30 — Saludo

> Buenos días. Somos el equipo de Prime School y presentamos el Sistema de Control de Seguimiento Académico y Matrículas, desarrollado para el curso SI53.

### 0:30–1:30 — Problema y objetivo

> El proceso manual de matrícula y seguimiento académico genera errores de cupos, duplicidad de matrículas y detección tardía de estudiantes en riesgo. Nuestro objetivo es automatizar matrícula, notas, asistencia, boletas y alertas tempranas, con control de acceso por roles.

Mencionar los cuatro roles: Administrador, Docente, Directivo y Apoderado.

### 1:30–3:00 — Arquitectura

> La aplicación es un monolito modular Spring Boot organizado en capas: vista JSP, controladores MVC, servicios con reglas de negocio y repositorios Spring Data JPA sobre PostgreSQL.

Mostrar el diagrama del README y explicar:

- Dependencias hacia interfaces e inyección por constructor.
- Servicios transaccionales para vacantes, notas, asistencia y alertas.
- Separación de responsabilidades y principios SOLID.
- Empaquetado WAR para Tomcat 10.1.

### 3:00–5:30 — Demostración

1. Iniciar sesión como administrador.
2. Mostrar dashboard y tarjetas.
3. Registrar una matrícula en una sección con vacante.
4. Mostrar el toast de éxito y la vacante descontada.
5. Intentar una matrícula duplicada y mostrar el error.
6. Abrir el modal de anulación y confirmar.
7. Iniciar sesión como docente.
8. Registrar una nota baja y una falta.
9. Mostrar la alerta generada.
10. Consultar la boleta del estudiante.

> Durante la demo, señalar los breadcrumbs, tabs, modal y toasts.

### 5:30–7:00 — Pruebas y seguridad

> Contamos con 63 pruebas: 30 unitarias con Mockito y 33 de integración con Spring Boot Test y MockMvc. Todas pasan sin fallos. La cobertura de servicios es 75.5 % de líneas y 73.1 % de instrucciones, medida con JaCoCo.

Mencionar:

- BCrypt para contraseñas.
- CSRF en formularios.
- RBAC en configuración y servicios.
- Consultas parametrizadas con JPA.
- Escape de salida con JSTL.
- Actuator protegido.
- Informe en `docs/INFORME_PRUEBAS_Y_SEGURIDAD.md`.

### 7:00–8:30 — Monitoreo y mantenimiento

> Los logs se escriben en `logs/app.log` con rotación de 10 MB y 30 días. Actuator expone salud y métricas; solo el administrador accede a métricas detalladas. Un scheduler revisa alertas diariamente a las 02:00. También se generó un backup real y se restauró en una base temporal: los conteos y las secuencias coinciden.

Mostrar:

- `logback-spring.xml`.
- `/actuator/health`.
- `scripts/backup_db.sh` o `.bat`.
- `backups/colegio_db_20261205_132142.dump` y `logs/backup.log`.
- `docs/PLAN_MONITOREO.md` y `docs/PLAN_MANTENIMIENTO.md`.

> El backup se validó con `pg_restore -l` y la restauración en `colegio_db_restore_test` terminó sin errores; luego se eliminó la base temporal.

### 8:30–9:30 — Despliegue

> El build genera `target/sistema-matricula.war`. Se copia en `webapps` de Tomcat 10.1 y se configuran `DB_URL`, `DB_USER` y `DB_PASSWORD` en `setenv`. La verificación se hace con `/actuator/health` y un smoke test por rol.

Mencionar el plan completo en `docs/PLAN_DESPLIEGUE.md` y el rollback con WAR y respaldo previos.

### 9:30–10:00 — Cierre

> El sistema cumple los módulos principales, aplica los cinco patrones de UI, cuenta con pruebas automatizadas, monitoreo, mantenimiento y un despliegue reproducible. Como trabajo futuro se plantean notificaciones por correo, auditoría persistente y secciones multianuales. Gracias; quedamos atentos a sus preguntas.

---

## 3. Preguntas probables y respuestas

| Pregunta | Respuesta sugerida |
|---|---|
| ¿Cómo evitan el sobrecupo? | El servicio valida y actualiza las vacantes dentro de una transacción con bloqueo pesimista sobre la sección. |
| ¿Cómo evitan matrículas duplicadas? | Se valida la matrícula vigente por estudiante y periodo, además de la restricción única en base de datos. |
| ¿Cómo se protegen las contraseñas? | Se almacenan como hashes BCrypt; nunca en texto plano. |
| ¿Qué pasa si falla una operación? | Las operaciones críticas son transaccionales y las excepciones se manejan de forma centralizada. |
| ¿Cómo monitorean la aplicación? | Logs con rotación, Actuator para salud/métricas y scripts de verificación. |
| ¿Cómo respaldan la base? | `pg_dump` diario con retención de 7 días. El 2026-12-05 se generó un backup de 47 KB, se validó con `pg_restore -l` y se restauró en una base temporal; conteos y secuencias coincidieron. |
| ¿Por qué no usan Docker? | El despliegue objetivo es WAR sobre Tomcat con PostgreSQL; se documentó el procedimiento sin contenedores para simplificar la puesta en marcha. |
| ¿Qué limitaciones tiene? | Notificaciones, auditoría persistente, evaluaciones ponderadas y secciones multianuales quedan como trabajo futuro. |

---

## 4. Checklist previo a la sustentación

- [ ] PostgreSQL en ejecución y `DB_PASSWORD` definida.
- [ ] Aplicación iniciada y `/actuator/health` responde `UP`.
- [ ] Usuarios semilla disponibles para los cuatro roles.
- [ ] Sección con vacante para la demo de matrícula.
- [ ] Estudiante sin matrícula vigente para la demo.
- [ ] Docente tutor asignado a la sección de la demo.
- [ ] Datos de nota y asistencia preparados.
- [ ] Navegador con sesión limpia.
- [ ] Reporte JaCoCo y documentos abiertos como respaldo.
- [ ] Backup `backups/colegio_db_20261205_132142.dump` y logs de backup/restauración disponibles.
- [ ] Cronómetro o temporizador visible.

---

## 5. Evidencias de apoyo

- `README.md`: arquitectura y flujo de matrícula en Mermaid.
- `docs/INFORME_PRUEBAS_Y_SEGURIDAD.md`: resultados y OWASP.
- `docs/PLAN_DESPLIEGUE.md`: despliegue y rollback.
- `docs/PLAN_MONITOREO.md`: KPIs y monitoreo.
- `docs/PLAN_MANTENIMIENTO.md`: backups, restauración verificada y cron jobs.
- `logs/backup.log` y `logs/restore.log`: evidencia de la prueba de respaldo/restauración.
- `target/site/jacoco/index.html`: cobertura.
- `target/surefire-reports/`: resultados de pruebas.
