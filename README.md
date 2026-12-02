# Users Management Desktop – Examen final (Unidad 4)

Aplicación Java de consola (arquitectura hexagonal) ampliada con **consultas SQL/JDBC del caso de
estudio Nómina**, base de datos **remota**, **exportación JSON / Excel / PDF (patrón Strategy)** y
**notificación por correo** vía SMTP externo.

- **CEA:** Sistema de gestión de nóminas (ejercicio "Nómina").
- **Estudiante:** Luis Avena Suárez – Ingeniería de Software, Universidad de Cartagena.

## 1. Requisitos y ejecución

- Java 17+ y Maven 3.9+.
- Una base MySQL remota (Aiven, TiDB Cloud, etc.) y una cuenta SMTP (p. ej. Brevo).

```bash
mvn clean test          # compila y corre las pruebas
```
Ejecutar la clase `com.jcaa.usersmanagement.Main` desde el IDE (IntelliJ: *Run 'Main.main()'*).

Menú principal → **[8] Consultas y reportes de nómina**.

## 2. Configuración (credenciales FUERA del repositorio)

`src/main/resources/application.properties` solo trae **marcadores**. Las credenciales reales se
leen, en este orden de prioridad (la última gana):

1. `application.properties` del classpath (marcadores)
2. Archivo externo `config/application-local.properties` (o la ruta en la variable `APP_CONFIG_FILE`)
3. Variables de entorno (`DB_HOST`, `DB_PORT`, `DB_NAME`, `DB_USERNAME`, `DB_PASSWORD`, `DB_SSL`,
   `SMTP_HOST`, `SMTP_PORT`, `SMTP_USERNAME`, `SMTP_PASSWORD`, `SMTP_FROM_ADDRESS`,
   `SMTP_FROM_NAME`, `REPORT_OUTPUT_DIR`, `REPORT_NOTIFICATION_TO`)

Pasos: `cp config/application-local.properties.example config/application-local.properties` y completar.
Ese archivo, `.env` y la carpeta `reports/` están en `.gitignore`.

**Parámetros que el docente necesita** (se entregan por Moodle/privado, nunca en el repo):

| Clave | Descripción |
|---|---|
| `db.host`, `db.port`, `db.name`, `db.username`, `db.password` | Base remota de prueba |
| `db.ssl` | `true` para Aiven / TiDB Cloud |
| `smtp.host`, `smtp.port` | Brevo: `smtp-relay.brevo.com` / `587` (STARTTLS) |
| `smtp.username`, `smtp.password` | Login y clave SMTP del proveedor |
| `smtp.from.address`, `smtp.from.name` | Remitente verificado |
| `report.notification.to` | Correo de prueba que recibe la notificación |
| `report.output.dir` | Carpeta de reportes (por defecto `reports/`) |

## 3. Base de datos remota (DDL / DML)

| Archivo | Contenido |
|---|---|
| `database/01_ddl.sql` | Creación de tablas (re-ejecutable, sin `CREATE DATABASE`/`USE`) |
| `database/02_dml.sql` | Datos de prueba ficticios (6 empleados, nómina de octubre 2026) |
| `docs/DER.png` (`docs/DER.dot`) | Diagrama entidad-relación |
| `docs/modelo-relacional.md` | Modelo relacional |

Migración: crear la base en el servicio, ejecutar `01_ddl.sql` y luego `02_dml.sql`
(p. ej. `mysql -h <host> -P <puerto> -u <user> -p --ssl-mode=REQUIRED <db> < database/01_ddl.sql`).
Como el servicio es MySQL, se reutiliza `mysql-connector-j` y solo cambia la configuración
(`db.ssl=true`). `src/main/resources/schema.sql` es el script antiguo (Unidad 3); la fuente de
verdad es `database/`.

## 4. Consultas implementadas (JDBC + `PreparedStatement`, sin ORM)

Todas en `PayrollQueryRepositoryJdbc`. Enunciados tomados del listado del CEA:

| # | Enunciado original | Filtros | Cruce / agregación |
|---|---|---|---|
| Q1 | "Consulta de empleados con el salario base más alto" | `top N` | contracts⋈categories; `MAX`, `COUNT`, `GROUP_CONCAT` |
| Q2 | "…empleados que han recibido bonificaciones por antigüedad en la empresa" | año, mes, mínimo de trienios | payrolls⋈employees⋈payroll_lines; `SUM`, `HAVING` |
| Q3 | "…empleados que están actualmente ocupando un cargo de jefatura o gerencia" | nivel: JEFATURA / GERENCIA / TODOS | employee_cargos⋈employees⋈cargos (vigencia por fechas) |
| Q4 | "…empleados que han recibido compensación adicional por trabajar en condiciones especiales, como turnos nocturnos o días festivos" | año, mes, tipo: NOCTURNO / FESTIVO / TODOS | payrolls⋈employees⋈payroll_lines; `SUM(CASE…)` |
| Q5 | "…empleados que han sido beneficiados con aumentos salariales en el último trimestre" | fecha desde (por defecto hoy−3 meses), % mínimo | salary_adjustments⋈employees; `COUNT`, `SUM`, `AVG` |

### Resultados esperados con los datos de prueba (verificados)

- **Q1, top 3** → Sofia Herrera Vega 8.500.000 · Laura Gomez Perez 5.500.000 · Carlos Mendoza Ruiz 3.800.000.
  Con top 5 se añaden Pedro Castillo Rios (3.800.000, 2 contratos activos) y Ana Beltran Diaz (2.500.000).
- **Q2, 2026-10, mín. 1** → Sofia (14 años, 4 trienios, 1.000.000) · Laura (10, 3, 540.000) · Carlos (7, 2, 240.000) · Pedro (3, 1, 120.000). Con mín. 3 solo Sofia y Laura.
- **Q3, TODOS** → Sofia (Gerente de Tecnología) · Carlos (Jefe de Soporte) · Laura (Jefe de Desarrollo). `GERENCIA` → solo Sofia. (Pedro y Marta tuvieron cargo, ya terminó; Ana es "OTRO").
- **Q4, 2026-10, TODOS** → Carlos 270.000 (180.000 nocturno + 90.000 festivo) · Pedro 150.000 · Ana 75.000. `NOCTURNO` → Carlos 180.000 y Pedro 150.000.
- **Q5, desde 2026-09-01, 0 %** → Sofia 500.000 (6,25 %) · Carlos 300.000 (8,57 %) · Laura 300.000 (5,77 %). Con % mínimo 6 → Sofia y Carlos.

## 5. Exportación (patrón Strategy) y correo

```
ReportExportStrategy (puerto/contrato)          application/port/out
 ├─ JsonReportExportStrategy   (Gson)           infrastructure/adapter/export
 ├─ ExcelReportExportStrategy  (Apache POI)
 └─ PdfReportExportStrategy    (OpenPDF)
ReportExportService (contexto: elige la estrategia por formato)   application/service
```
Tras cada consulta, la consola ofrece exportar y luego notificar. El archivo se guarda en
`reports/<consulta>_<fecha>.<ext>`.

Correo: `ReportNotificationService` → `EmailSenderPort` → `JavaMailEmailSenderAdapter` (SMTP/Brevo).
Envía nombre de la consulta, fecha, formato y cantidad de registros (plantilla
`templates/report-generated.html`). No incluye contraseñas ni datos personales.

### Manejo de fallos
- **Base remota caída:** la conexión es perezosa (`LazyConnectionProvider`); la app arranca igual, la consola informa
  `[BASE DE DATOS] No se pudo conectar…` y vuelve al menú. Para provocarlo: cambia `db.host` o `DB_HOST`.
- **Correo falla:** se muestra `[EXPORTACIÓN] OK` y por separado `[NOTIFICACIÓN] FALLÓ`; el archivo se conserva y puede
  reintentarse con la opción **[6]** del submenú. Para provocarlo: usa una `smtp.password` incorrecta.

## 6. Recorrido de una consulta en el código (para el video)

`UserManagementCli` (opción 8) → `PayrollReportsCli` → `PayrollReportController` →
`PayrollReportQueriesUseCase` / `PayrollReportQueryService` → **`PayrollQueryPort`** (puerto de salida) →
`PayrollQueryRepositoryJdbc` (JDBC). Exportar: `ExportReportUseCase` → `ReportExportService` →
`ReportExportStrategy`. Correo: `NotifyReportGeneratedUseCase` → `ReportNotificationService` →
**`EmailSenderPort`** → `JavaMailEmailSenderAdapter`.
