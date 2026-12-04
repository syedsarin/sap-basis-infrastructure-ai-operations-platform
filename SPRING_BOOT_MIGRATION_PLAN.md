# Spring Boot Migration Plan (Python FastAPI → Java 17 Spring Boot)

- **Branch:** `spring-boot-migration` (`main` untouched)
- **Target Runtime:** Windows 11, Java `17.0.9` LTS (verified installed), Maven Wrapper (`mvnw` / `mvnw.cmd` — no global `mvn` required)
- **Frontend Preserved:** Existing React 19 + Vite 6 + Tailwind CSS v4 application (`frontend/`) remains untouched and 100% API-compatible.
- **Database Preserved:** Existing SQLite schema and data (`backend/data/sap_ops.db`) remain intact and never committed to Git.
- **Python Backend Preserved:** Original `backend/` remains untouched during planning and parallel verification.

---

## 1. Proposed Java Project Structure

Create the Spring Boot backend in a separate sibling folder `backend-java/` (leaving `backend/` intact until cutover & verification complete):

```text
<project-root>/
├── frontend/                              # Existing React app (unchanged)
├── backend/                               # Existing Python FastAPI app (preserved until cutover)
│   ├── data/sap_ops.db                    # Shared local SQLite DB (or referenced via SPRING_DATASOURCE_URL)
│   └── sample_logs/                       # Shared 6 simulated SAP sample log files
├── backend-java/                          # New Spring Boot 3.3.x / Java 17 backend
│   ├── .mvn/wrapper/
│   │   ├── maven-wrapper.properties
│   │   └── maven-wrapper.jar              # Bootstrapped without global Maven
│   ├── mvnw
│   ├── mvnw.cmd
│   ├── pom.xml
│   ├── .env.example
│   └── src/
│       ├── main/
│       │   ├── java/com/sapbasis/ops/
│       │   │   ├── SapBasisOpsApplication.java
│       │   │   ├── config/
│       │   │   │   ├── AppProperties.java          # CORS, DB path, upload limit, sampleLogsDir, OpenAI settings
│       │   │   │   ├── CorsConfig.java             # Allows http://localhost:5173 & http://127.0.0.1:5173
│       │   │   │   ├── OpenApiConfig.java          # Swagger /docs & /openapi.json parity
│       │   │   │   └── SqlitePragmaConfig.java     # PRAGMA foreign_keys=ON & journal_mode=WAL
│       │   │   ├── exception/
│       │   │   │   ├── AppException.java
│       │   │   │   ├── ErrorEnvelope.java          # Matches FastAPI {"error":{code,message,details},"timestamp"}
│       │   │   │   └── GlobalExceptionHandler.java # @RestControllerAdvice (400/404/413/415/422/500)
│       │   │   ├── security/
│       │   │   │   ├── UploadValidator.java        # .log/.txt/.csv, <=5MB, sanitize filename, reject \x00
│       │   │   │   └── ScriptAllowlistValidator.java
│       │   │   ├── domain/entity/                  # 7 JPA entities matching existing SQLite tables
│       │   │   │   ├── SystemMetricEntity.java
│       │   │   │   ├── AlertEntity.java
│       │   │   │   ├── LogAnalysisEntity.java
│       │   │   │   ├── LogEntryEntity.java
│       │   │   │   ├── BackgroundJobHistoryEntity.java
│       │   │   │   ├── AutomationHistoryEntity.java
│       │   │   │   └── ApplicationSettingsEntity.java
│       │   │   ├── domain/converter/
│       │   │   │   └── SqliteTimestampConverter.java # Reads/writes SQLAlchemy ISO timestamps safely
│       │   │   ├── repository/                     # Spring Data JPA repositories
│       │   │   │   ├── SystemMetricRepository.java
│       │   │   │   ├── AlertRepository.java
│       │   │   │   ├── LogAnalysisRepository.java
│       │   │   │   ├── BackgroundJobHistoryRepository.java
│       │   │   │   ├── AutomationHistoryRepository.java
│       │   │   │   └── ApplicationSettingsRepository.java
│       │   │   ├── dto/                            # Explicit @JsonProperty DTOs matching React contracts
│       │   │   ├── service/
│       │   │   │   ├── WindowsMonitorService.java  # REAL WINDOWS DATA via OSHI (never imports simulator)
│       │   │   │   ├── SapProvider.java            # Interface decoupling Simulated vs future live SAP
│       │   │   │   ├── LogAnalyzerService.java
│       │   │   │   ├── AiTroubleshooterService.java
│       │   │   │   ├── AutomationService.java
│       │   │   │   ├── ReportsService.java
│       │   │   │   └── SettingsService.java
│       │   │   ├── simulator/
│       │   │   │   ├── SapScenarios.java           # 5 consistent S4H scenarios
│       │   │   │   └── SimulatedSapProvider.java   # Implements SapProvider (SIMULATED_DATA)
│       │   │   └── controller/                     # 8 @RestController classes
│       │   │       ├── HealthController.java
│       │   │       ├── InfrastructureController.java
│       │   │       ├── SapSimulatorController.java
│       │   │       ├── LogsController.java
│       │   │       ├── AiController.java
│       │   │       ├── AutomationController.java
│       │   │       ├── ReportsController.java
│       │   │       └── AlertsSettingsController.java
│       │   └── resources/
│       │       ├── application.yml
│       │       └── sample_logs/                    # Symlink/copy or configured path to backend/sample_logs
│       └── test/java/com/sapbasis/ops/
│           ├── controller/                         # @WebMvcTest / MockMvc endpoint tests
│           ├── service/                            # JUnit 5 + Mockito (mocked OSHI, mocked OpenAI)
│           └── repository/                         # Temp-file SQLite persistence & restart tests
└── SPRING_BOOT_MIGRATION_PLAN.md
```

---

## 2. Java 17 & Spring Boot Dependency List (`pom.xml`)

Target **Spring Boot `3.3.6`** (stable Java 17 LTS baseline, lightweight memory footprint for 8 GB RAM):

| Dependency | Artifact | Purpose |
| :--- | :--- | :--- |
| **Spring Web** | `org.springframework.boot:spring-boot-starter-web` | Embedded Tomcat REST controllers, `RestClient`, multipart upload, Jackson JSON |
| **Spring Validation** | `org.springframework.boot:spring-boot-starter-validation` | Bean Validation (`@NotBlank`, `@Min`, `@Max`, `@Pattern`) replacing Pydantic v2 |
| **Spring Data JPA** | `org.springframework.boot:spring-boot-starter-data-jpa` | Hibernate 6 ORM & repository CRUD replacing SQLAlchemy 2.0 |
| **SQLite JDBC** | `org.xerial:sqlite-jdbc:3.46.1.3` | Pure local SQLite 3 driver |
| **Hibernate Dialect** | `org.hibernate.orm:hibernate-community-dialects` | Official `org.hibernate.community.dialect.SQLiteDialect` for Hibernate 6 |
| **OSHI** | `com.github.oshi:oshi-core:6.6.5` | Cross-platform Java OS/hardware monitoring (CPU, RAM, disks, processes, Windows services, uptime) replacing `psutil` |
| **Apache Commons CSV** | `org.apache.commons:commons-csv:1.12.0` | Clean RFC-4180 CSV parsing (`.csv` log uploads) and CSV export generation |
| **SpringDoc OpenAPI** | `org.springdoc:springdoc-openapi-starter-webmvc-ui:2.6.0` | Generates `/openapi.json` and Swagger UI at `/docs` (`springdoc.swagger-ui.path=/docs`) |
| **Spring Boot Test** | `org.springframework.boot:spring-boot-starter-test` (`test`) | JUnit 5, Mockito, AssertJ, MockMvc |

> **Maven Wrapper Strategy (No Global Maven):** Bootstrap `.mvn/wrapper/maven-wrapper.jar`, `mvnw`, and `mvnw.cmd` using Java 17 (`java` / PowerShell `Invoke-WebRequest` from Apache Maven Wrapper distribution or `maven-wrapper-3.3.2.jar`) and set Maven local repo inside `D:\` (`-Dmaven.repo.local=..` or `.mvn/maven.config`) to protect `C:` drive free space.

---

## 3. Complete API Migration Mapping

Every route path, HTTP method, query parameter, request body, and JSON field name from `backend/app/api/*.py` and `frontend/src/api/platformApi.js` is preserved 1:1.

| FastAPI Router & Method | Spring Boot Controller & Method | Endpoint & Params | Key DTO / Compatibility Notes |
| :--- | :--- | :--- | :--- |
| `health.read_root` | `HealthController.readRoot` | `GET /` | `{ message, docs_url, health_url }` |
| `health.get_health` | `HealthController.getHealth` | `GET /api/health` | Runs `SELECT 1` on SQLite; returns `{ status, app_name, version, environment, java_version, os, database, timestamp }` |
| `infrastructure.get_infrastructure_overview` | `InfrastructureController.getOverview` | `GET /api/infrastructure/overview` | Collects OSHI metrics, persists `SystemMetrics`, syncs threshold alerts; `REAL_WINDOWS_DATA` |
| `infrastructure.get_infrastructure_cpu` | `InfrastructureController.getCpu` | `GET /api/infrastructure/cpu?range=1H\|6H\|24H` | Validates `range` (`422` on invalid) |
| `infrastructure.get_infrastructure_memory` | `InfrastructureController.getMemory` | `GET /api/infrastructure/memory?range=1H\|6H\|24H` | Live RAM + SQLite history points |
| `infrastructure.get_infrastructure_disk` | `InfrastructureController.getDisk` | `GET /api/infrastructure/disk` | All accessible fixed Windows volumes |
| `infrastructure.get_infrastructure_processes` | `InfrastructureController.getProcesses` | `GET /api/infrastructure/processes?search=&limit=50` | `@Min(1) @Max(200)` validation on `limit` |
| `infrastructure.get_infrastructure_services` | `InfrastructureController.getServices` | `GET /api/infrastructure/services?search=&status=` | Windows services via OSHI `OperatingSystem.getServices()` |
| `sap_simulator.get_simulator_overview` | `SapSimulatorController.getOverview` | `GET /api/sap/simulator/overview` | `SIMULATED_DATA`; explicit `@JsonProperty` for `instanceStatus`, `activeWPs`, `failedJobs`, `rfcStatus`, `dbStatus`, etc. |
| `sap_simulator.switch_simulator_scenario` | `SapSimulatorController.switchScenario` | `POST /api/sap/simulator/scenario` | Body `{ scenario_id }`; persists in `application_settings`, syncs `background_job_history` & `alerts` |
| `sap_simulator.get_work_processes` | `SapSimulatorController.getWorkProcesses` | `GET /api/sap/simulator/work-processes?type=&status=` | Supports `ALL\|DIA\|BTC\|UPD\|SPO\|ENQ` & `ALL\|RUNNING\|WAITING\|PRIV\|ON HOLD` |
| `sap_simulator.get_background_jobs` | `SapSimulatorController.getBackgroundJobs` | `GET /api/sap/simulator/background-jobs?status=` | Supports `Scheduled`, `Released`, `Active`, `Finished`, `Cancelled` |
| `sap_simulator.get_rfc_connections` | `SapSimulatorController.getRfcConnections` | `GET /api/sap/simulator/rfc-connections` | Lists 6 simulated `SM59` destinations |
| `sap_simulator.test_rfc_connection` | `SapSimulatorController.testRfcConnection` | `POST /api/sap/simulator/rfc-connections/{name}/test` | Simulated `SM59` ping (`404 RFC_DESTINATION_NOT_FOUND` if unknown) |
| `sap_simulator.get_simulator_alerts` | `SapSimulatorController.getAlerts` | `GET /api/sap/simulator/alerts?include_resolved=` | Reads `SIMULATED_DATA` alerts from `alerts` table |
| `logs.list_log_presets` | `LogsController.listPresets` | `GET /api/logs/presets` | Lists 6 built-in simulated SAP sample logs |
| `logs.upload_log_file` | `LogsController.uploadLog` | `POST /api/logs/upload` (`multipart/form-data`) | Validates `.log/.txt/.csv` (`415`), `<=5MB` (`413`), non-empty/non-binary (`400`) |
| `logs.analyze_log` | `LogsController.analyzeLog` | `POST /api/logs/analyze` | Analyzes preset or raw text, persists `LogAnalysis` + `LogEntries` |
| `logs.get_log_history` | `LogsController.getHistory` | `GET /api/logs/history` | Returns saved `log_analyses` newest first |
| `logs.get_log_detail` | `LogsController.getDetail` | `GET /api/logs/history/{id}?severity=&search=` | Filters persisted entries (`404 LOG_ANALYSIS_NOT_FOUND`) |
| `logs.export_log_analysis` | `LogsController.exportAnalysis` | `GET /api/logs/history/{id}/export?format=csv\|json` | Streams `Content-Disposition: attachment` bytes |
| `ai.get_ai_sample_cases` | `AiController.getCases` | `GET /api/ai/cases` | Lists 9 SAP Basis KB signatures |
| `ai.troubleshoot_error` | `AiController.troubleshoot` | `POST /api/ai/troubleshoot` | Uses OpenAI `RestClient` if configured, else 9-case rule-based fallback (`AI_ADVISORY`) |
| `automation.get_automation_scripts` | `AutomationController.getScripts` | `GET /api/automation/scripts` | Lists `SCR-01`–`SCR-04` + latest SQLite run |
| `automation.execute_automation_script` | `AutomationController.execute` | `POST /api/automation/execute` | Strict allowlist (`400 DISALLOWED_SCRIPT_ID`), persists to `automation_history` |
| `automation.get_automation_history` | `AutomationController.getHistory` | `GET /api/automation/history?limit=20` | Lists persisted runs |
| `reports.list_reports` | `ReportsController.listReports` | `GET /api/reports?category=ALL` | Builds all 6 consolidated reports from SQLite |
| `reports.generate_report` | `ReportsController.generateReport` | `POST /api/reports/generate` | Generates timestamped report snapshot |
| `reports.export_report` | `ReportsController.exportReport` | `GET /api/reports/{id}/export?format=csv\|json` | Streams actual persisted SQLite report rows |
| `alerts_settings.get_unified_alerts` | `AlertsSettingsController.getAlerts` | `GET /api/alerts?source=&limit=` | Unified `REAL_WINDOWS_DATA` + `SIMULATED_DATA` alerts |
| `alerts_settings.get_application_settings` | `AlertsSettingsController.getSettings` | `GET /api/settings` | Non-secret settings + `openai_configured` boolean |
| `alerts_settings.update_application_settings` | `AlertsSettingsController.updateSettings` | `PUT /api/settings` | Validates polling (`5\|10\|30`) & thresholds (`50–95`) |

---

## 4. Database Migration Strategy (Existing SQLite Schema Preserved)

The existing SQLite database (`backend/data/sap_ops.db`) already contains 7 tables (`system_metrics`, `alerts`, `log_analyses`, `log_entries`, `background_job_history`, `automation_history`, `application_settings`) with 12 indexes, 3 check constraints (`ck_cpu_thresh`, `ck_ram_thresh`, `ck_disk_thresh`), and 1 foreign key (`log_entries.analysis_id -> log_analyses.id ON DELETE CASCADE`).

* **Zero Schema Destruction:** Set `spring.jpa.hibernate.ddl-auto=none` (or `validate` after testing column type mappings) in production `application.yml` so Hibernate never drops, alters, or resets existing tables or records.
* **Connection Pragmas:** Configure a custom `DataSource` / `HikariConfig` connection init SQL (`PRAGMA foreign_keys=ON; PRAGMA journal_mode=WAL; PRAGMA busy_timeout=5000;`) and `maximum-pool-size=1` (or `2` with WAL) to prevent SQLite `SQLITE_BUSY` locking errors.
* **Idempotent Startup Seeding:** Replicate `db_init.py`'s `ApplicationRunner` startup seeder: create missing tables via `CREATE TABLE IF NOT EXISTS` (only on a brand-new empty DB), insert `ApplicationSettings(id=1)` if absent, and seed the 6 baseline `background_job_history` rows only if empty.
* **Timestamp Format Compatibility:** SQLAlchemy wrote UTC timestamps as ISO strings (e.g., `2026-12-03 18:03:16.123456`). Implement a JPA `@Converter(autoApply = true)` (`SqliteTimestampConverter`) converting between `java.time.Instant` and `yyyy-MM-dd HH:mm:ss.SSSSSS` (handling optional fractional seconds and `T`/`Z` suffixes) so Spring Boot reads every existing Python-created row cleanly!

---

## 5. Windows Monitoring Migration (`psutil` → OSHI)

`WindowsMonitorService` uses **`oshi.SystemInfo`** (`oshi-core`) and never imports from `com.sapbasis.ops.simulator`:

| Python `psutil` Call | Java OSHI / JDK Equivalent | Notes |
| :--- | :--- | :--- |
| `psutil.cpu_percent(interval=0.15)` & `percpu=True` | `CentralProcessor.getSystemCpuLoadTicks()` → short `150ms` sleep → `getSystemCpuLoadBetweenTicks(prevTicks)` & `getProcessorCpuLoadBetweenTicks(prevProcTicks)` | Maintain a cached `long[] prevTicks` bean state for non-blocking subsequent polls + `150ms` fallback on first call |
| `psutil.cpu_count(logical=False/True)` | `processor.getPhysicalProcessorCount()` / `processor.getLogicalProcessorCount()` | Exact match |
| `psutil.virtual_memory()` | `GlobalMemory`: `getTotal()`, `getAvailable()`, `used = total - available` | Exact bytes → GB conversion (`1024^3`) |
| `psutil.disk_partitions()` + `disk_usage()` | `OperatingSystem.getFileSystem().getFileStores()` (`fs.getMount()`, `fs.getType()`, `fs.getTotalSpace()`, `fs.getUsableSpace()`) | Skip CD-ROM / zero-capacity virtual mounts (`totalSpace == 0`) and catch `SecurityException` |
| `psutil.process_iter(...)` | `os.getProcesses(limit, ProcessSorting.RSS_DESC)` (`processID`, `name`, `state`, `residentSetSize`, `processCpuLoadCumulative`, `user`) | OSHI handles inaccessible system PIDs safely without crashing; filter by `search` before limiting |
| `psutil.win_service_iter()` | `os.getServices()` (`OSService`: `name`, `state`, `processID`) | Note: OSHI `OSService` exposes `name`, `state`, and `processID` (may not expose Windows `displayName` or `startType` on all services—use `name` fallback cleanly and catch JNA/Win32 errors gracefully) |
| `psutil.boot_time()` | `os.getSystemBootTime()` & `os.getSystemUptime()` | Exact seconds & formatted `Xd XXh XXm` |
| `sys.getwindowsversion().build >= 22000` | `os.getVersionInfo().getBuildNumber()` | Identifies `Windows 11 (Build ...)` accurately |

---

## 6. AI Troubleshooting Migration

* Port the exact 9-signature `AI_KNOWLEDGE_BASE` (`TSV_TNEW_PAGE_ALLOC_FAILED`, `RFC_COMMUNICATION_FAILURE`, `HANA_DB_CONNECTION_FAILURE`, `SQL_ERROR_129_HANA_ALLOC`, `DB_LOCK_CONTENTION`, `WP_TERMINATION_OR_TIMEOUT`, `BACKGROUND_JOB_CANCELLED`, `AUTHORIZATION_FAILURE`, `SYSTEM_STARTUP_SHUTDOWN_ERROR`) + `GENERAL_BASIS_TRIAGE` fallback into `AiTroubleshooterService`.
* Read optional `OPENAI_API_KEY` and `OPENAI_MODEL` strictly from environment (`${OPENAI_API_KEY:}`) via `AppProperties`—never persisted in SQLite and never returned by `/api/settings` (only `openai_configured: boolean`).
* Use Spring 6 synchronous `RestClient` (`timeout = 12s`) to call `https://api.openai.com/v1/chat/completions` when `OPENAI_API_KEY` is non-blank, catching any HTTP/JSON exception and falling back seamlessly to `engine_mode = "rule_based"`.

---

## 7. Automation Center Migration (Safe Allowlist)

* Keep `ScriptAllowlistValidator` + an immutable `Map<String, AutomationScriptDefinition>` containing only `SCR-01`, `SCR-02`, `SCR-03`, and `SCR-04`:
  * `SCR-01`: Calls `WindowsMonitorService.collectAndPersistOverview()` + `getDiskMetrics()` + threshold check.
  * `SCR-02`: Calls `WindowsMonitorService.getCpuMetrics()` + `getMemoryMetrics()` + `getDiskMetrics()` + threshold comparison.
  * `SCR-03`: Calls `WindowsMonitorService.getRunningProcesses(15)` + `getWindowsServices()`.
  * `SCR-04`: Validates `preset_id` against the 6 built-in presets and runs `LogAnalyzerService.analyzePreset()`.
* Reject unknown `script_id` with HTTP `400 DISALLOWED_SCRIPT_ID`. Prohibit `Runtime.exec`, `ProcessBuilder`, and script engines (`ScriptEngine`). Wrap execution in `try/catch` to persist failed runs safely into `automation_history`.

---

## 8. Testing Strategy (JUnit 5 + Mockito)

1. **Controller & Validation Tests (`@WebMvcTest` + `MockMvc`):**
   * Verify all 31 endpoints, query param validation (`range=99H` → `422`, `limit=999` → `422`), upload security (`.exe` → `415`, `>5MB` → `413`, `\x00` binary / empty → `400`), error JSON envelope structure, and exact `@JsonProperty` field names matching React.
2. **Service Unit Tests (JUnit 5 + Mockito):**
   * Mock OSHI `SystemInfo`, `HardwareAbstractionLayer`, `CentralProcessor`, `GlobalMemory`, `OperatingSystem`, and `OSFileStore`—zero dependence on host hardware values.
   * Test threshold alert deduplication & auto-resolution, `AccessDenied` / empty service resilience, 5 SAP simulator scenarios, 9 AI KB patterns, mocked OpenAI success & network-failure fallback, and `SCR-01`..`SCR-04` + failure persistence.
3. **SQLite Persistence & Restart Tests (`@SpringBootTest` with `@TempDir` SQLite file):**
   * Verify Hibernate reads/writes all 7 existing tables, cascade deletes `log_entries`, check constraints (`50–95`), and survives `EntityManagerFactory` / Spring context reload against the same temp `.db` file.

---

## 9. Phased Implementation Stages

| Stage | Scope | Verification Gate |
| :--- | :--- | :--- |
| **Phase 1** *(Done)* | Bootstrap `backend-java/` with `pom.xml`, Maven Wrapper (`mvnw.cmd`), `application.properties`, `/api/health`, CORS, and `GlobalExceptionHandler` | `.\mvnw.cmd test` (5/5 pass) + `/api/health` (`200 OK`) |
| **Phase 2** *(Done)* | Implement all 7 JPA entities, `SqliteTimestampConverter`, 7 repositories, and SQLite PRAGMA/Hikari config (`ddl-auto=none`) against `../backend/data/sap_ops.db` | `.\mvnw.cmd clean test` (11/11 pass, including read-only live DB verification & isolated temp-DB write/FK/cascade tests) |
| **Phase 3** *(Done)* | Implement `WindowsMonitorService` (OSHI `6.6.5`) + `InfrastructureController` (`/api/infrastructure/*`), throttled snapshot persistence (`persistSnapshots` guard), and safe unavailable-metric handling | `.\mvnw.cmd clean test` (16/16 pass) + live port `8001` verification of all 6 `/api/infrastructure/*` endpoints |
| **Phase 4** *(Done)* | Implement `SapProvider`, `SapScenarioCatalog`, `SimulatedSapProvider`, `SapSimulatorService`, DTOs, and `SapSimulatorController` (`/api/sap/simulator/*`) with 5 consistent scenarios, SM50/SM37/SM59 simulation, and SQLite settings/jobs/alerts persistence | `.\mvnw.cmd clean test` (22/22 pass) + live port `8001` verification of all 7 `/api/sap/simulator/*` endpoints across all 5 scenarios against a temp DB copy |
| **Phase 5** *(Done)* | Implement Phase 5A–5E: `UploadValidator` + `LogAnalyzerService` + `LogsController`; `AiKnowledgeBase` + `AiTroubleshooterService` (9 KB cases + `RestClient` OpenAI + rule-based fallback) + `AiController`; `ScriptAllowlistValidator` + `AutomationService` (`SCR-01`–`SCR-04` with timeout protection) + `AutomationController`; `AlertService` + `SettingsService` + `AlertsSettingsController`; `ReportsService` (6 consolidated reports + CSV/JSON exports via Commons CSV) + `ReportsController` | `.\mvnw.cmd clean test` (30/30 pass across unit + Mockito + `MockRestServiceServer` + `@TempDir` integration suites) + live port `8001` verification of all 5A–5E endpoints against a temp DB copy (original `sap_ops.db` row counts unchanged) |
| **Phase 6** *(Done)* | Configure `frontend/vite.config.js` proxy + `frontend/.env.example` + `client.js` for `localhost:8000`, verify `npm run build` + `.\mvnw.cmd clean package`, verify all 31 API calls + CORS + upload + CSV/JSON exports live, and manually verify all 11 React pages in browser | `.\mvnw.cmd clean package` (`30/30`), `npm run build`, live 31-endpoint + CORS verification, and user browser sign-off across all 11 pages |
| **Phase 7** *(Done)* | Relocate `sap_ops.db` to `backend-java/data/sap_ops.db` with WAL checkpoint & SHA-256 verification, enable `app.monitoring.persist-snapshots=true`, remove `backend/`, finalize docs & `PYTHON_REMOVAL_AUDIT.md`, and push `spring-boot-migration` | Verified DB SHA-256 & counts, `.\mvnw.cmd clean test`, `.\mvnw.cmd clean package`, `npm run build`, and `git diff --cached --check` |

### Phase 5 Known Limitations & Notes

* **Windows Service Startup Type (OSHI):** `OSService` in OSHI `6.6.5` provides `name`, `state`, and `processID`, so `GET /api/infrastructure/services` reports `start_type = "N/A (OSHI)"` and `display_name = name` transparently rather than querying Windows SCM or fabricating startup modes.
* **OpenAI Integration Scope:** Live OpenAI `RestClient` HTTP calls (`https://api.openai.com/v1/chat/completions`) are verified via `MockRestServiceServer` tests (`engine_mode = "openai"` on HTTP `200`, graceful `rule_based` fallback on HTTP `500` or malformed JSON); runtime uses `rule_based` automatically unless `OPENAI_API_KEY` is provided via environment variables.
* **Custom Generated Report IDs:** Built-in consolidated reports (`RPT-WIN-INFRA`, `RPT-SAP-ENV`, `RPT-SAP-LOGS`, `RPT-AI-ADVISORY`, `RPT-ALERTS`, `RPT-AUTOMATION`) compute dynamically from SQLite on every request, while custom `POST /api/reports/generate` snapshot IDs (`RPT-<PREFIX>-YYYYMMDD-HHMMSS`) are held in memory matching FastAPI behavior.
* **OpenAPI / Swagger UI:** `springdoc-openapi` (`/docs`, `/openapi.json`) is left for Phase 6 cutover if desired alongside React end-to-end verification.

---

## 10. Risks & Compatibility Issues

1. **Mixed JSON Naming (`snake_case` vs `camelCase`) in Existing React Frontend:**
   * *Risk:* FastAPI endpoints return both `snake_case` (`cpu_percent`, `data_source`, `is_simulated`, `engine_mode`) and `camelCase` (`instanceStatus`, `activeWPs`, `wpNo`, `lastTestResult`, `sourceType`). Spring's default Jackson config serializes Java camelCase only.
   * *Mitigation:* Annotate every DTO field explicitly with `@JsonProperty("...")` matching `docs/api-contracts.md` and `frontend/src/` verbatim, and assert exact JSON keys in `MockMvc` tests.
2. **SQLAlchemy vs. Hibernate SQLite `DATETIME` Parsing:**
   * *Risk:* `sqlite-jdbc` fails if SQLAlchemy-written ISO timestamps (`YYYY-MM-DD HH:MM:SS.ffffff`) don't match JDBC's default date parser.
   * *Mitigation:* Use `SqliteTimestampConverter` storing/parsing `TEXT` ISO timestamps cleanly instead of relying on `sqlite-jdbc`'s native `ResultSet.getTimestamp()`.
3. **Hibernate `ddl-auto` Limitations with SQLite:**
   * *Risk:* Hibernate's `ddl-auto=update` often fails on SQLite `ALTER TABLE` / foreign-key introspection.
   * *Mitigation:* Keep `ddl-auto=none` (or `validate`) and handle schema verification via explicit idempotent SQL checks.
4. **`&` Character in Workspace Folder Name on Windows (`mvnw.cmd`):**
   * *Risk:* Just like `vite.cmd` failed earlier because `SAP Basis Infrastructure & AI Operations Platform` contains `&`, `cmd.exe` batch scripts (`mvnw.cmd`) can break if `%~dp0` or `%CD%` is expanded unquoted.
   * *Mitigation:* Test `mvnw.cmd` immediately in Phase 1; if `&` trips `mvnw.cmd`, invoke Maven Wrapper safely via `java -cp .mvn/wrapper/maven-wrapper.jar ...` or fix quoting cleanly in a local helper script.
5. **OSHI `OSService` Metadata Parity vs. `psutil.win_service_iter()`:**
   * *Risk:* OSHI `OSService` provides `name`, `state`, and `processID`, whereas `psutil` also returned `display_name` and `start_type`.
   * *Mitigation:* Map `display_name` to `service.getName()` (or query Windows `sc qc` safely via allowlisted read-only call if needed, or document `start_type = "Windows Service"` fallback—React displays strings gracefully).
6. **Memory Budget (8 GB RAM):**
   * *Risk:* Spring Boot + Tomcat + Hibernate + OSHI + Vite dev server uses more RAM (~350–500 MB) than FastAPI (~60 MB).
   * *Mitigation:* Configure `-Xms128m -Xmx384m` JVM heap limits in `.mvn/jvm.config` / run instructions and keep Hikari pool size at `1–2`.
7. **Spring Validation (`400`) vs. FastAPI (`422`) Status Codes:**
   * *Risk:* Spring throws `MethodArgumentNotValidException` / `HandlerMethodValidationException` (`400` by default), while existing error tests/contracts expect `422 VALIDATION_ERROR`.
   * *Mitigation:* Map validation exceptions explicitly to HTTP `422` with `{"error": {"code": "VALIDATION_ERROR", ...}}` in `GlobalExceptionHandler`.
