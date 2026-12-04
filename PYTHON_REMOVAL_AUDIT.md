# Python FastAPI Removal Readiness Audit (`PYTHON_REMOVAL_AUDIT.md`)

- **Branch:** `spring-boot-migration`
- **Scope:** Side-by-side parity audit between the legacy Python FastAPI backend (removed in Phase 7 after checkpoint commit `1c0ada4`) and `backend-java/` (Java 17 / Spring Boot `3.3.6`), plus React `frontend/` compatibility.
- **Cutover Status:** **COMPLETED IN PHASE 7** — User confirmed all 11 React pages verified live against Spring Boot, `sap_ops.db` was safely relocated to `backend-java/data/sap_ops.db` (SHA-256 verified), `app.monitoring.persist-snapshots` defaulted to `true`, and `backend/` was removed.

---

## 1. API Routes Comparison (`31` `/api/*` Endpoints + Root & Docs)

| Original FastAPI Endpoint | Java Spring Boot Equivalent | Verification Evidence | Status |
| :--- | :--- | :--- | :--- |
| `GET /` (`health.read_root`) | `HealthController.getRoot()` | `HealthControllerIntegrationTest`, live HTTP `8001` (`200 OK`) | COMPLETE |
| `GET /api/health` | `HealthController.getHealth()` | `HealthControllerIntegrationTest`, live HTTP `8001` (`database: "connected"`) | COMPLETE |
| `GET /docs` & `/openapi.json` | *(Not added; Actuator `/actuator/health` & `/actuator/info` exposed)* | `springdoc-openapi` deferred; unused by React UI | MISSING |
| `GET /api/infrastructure/overview` | `InfrastructureController.getOverview()` | `WindowsMonitorServiceTest`, `InfrastructureControllerIntegrationTest`, live `8001` | COMPLETE |
| `GET /api/infrastructure/cpu` | `InfrastructureController.getCpu(range)` | `WindowsMonitorServiceTest`, `InfrastructureControllerIntegrationTest`, live `8001` | COMPLETE |
| `GET /api/infrastructure/memory` | `InfrastructureController.getMemory(range)` | `WindowsMonitorServiceTest`, `InfrastructureControllerIntegrationTest`, live `8001` | COMPLETE |
| `GET /api/infrastructure/disk` | `InfrastructureController.getDisk()` | `WindowsMonitorServiceTest`, `InfrastructureControllerIntegrationTest`, live `8001` | COMPLETE |
| `GET /api/infrastructure/processes` | `InfrastructureController.getProcesses(search, limit)` | `WindowsMonitorServiceTest`, `InfrastructureControllerIntegrationTest`, live `8001` | COMPLETE |
| `GET /api/infrastructure/services` | `InfrastructureController.getServices(search, status)` | `WindowsMonitorServiceTest`, live `8001` (296 services; OSHI `start_type: "N/A (OSHI)"`) | PARTIAL |
| `GET /api/sap/simulator/overview` | `SapSimulatorController.getOverview()` | `SapSimulatorControllerIntegrationTest`, live `8001` (`SIMULATED_DATA`) | COMPLETE |
| `POST /api/sap/simulator/scenario` | `SapSimulatorController.switchScenario(...)` | Verified all 5 scenarios + `422` validation (`SapSimulatorControllerIntegrationTest`, live `8001`) | COMPLETE |
| `GET /api/sap/simulator/work-processes` | `SapSimulatorController.getWorkProcesses(type, status)` | Verified `{DIA,BTC,UPD,SPO,ENQ}` + `PRIV` filter (`SapSimulatorControllerIntegrationTest`, live `8001`) | COMPLETE |
| `GET /api/sap/simulator/background-jobs` | `SapSimulatorController.getBackgroundJobs(status)` | Verified all 5 statuses (`SapSimulatorControllerIntegrationTest`, live `8001`) | COMPLETE |
| `GET /api/sap/simulator/rfc-connections` | `SapSimulatorController.getRfcConnections()` | Verified 6 SM59 destinations (`SapSimulatorControllerIntegrationTest`, live `8001`) | COMPLETE |
| `POST /api/sap/simulator/rfc-connections/{name}/test` | `SapSimulatorController.testRfcConnection(name)` | Verified pass, fail, and `404 RFC_DESTINATION_NOT_FOUND` | COMPLETE |
| `GET /api/sap/simulator/alerts` | `SapSimulatorController.getAlerts(includeResolved)` | Verified dedup + `healthy` auto-resolve (`SapSimulatorControllerIntegrationTest`, live `8001`) | COMPLETE |
| `GET /api/logs/presets` | `LogsController.listPresets()` | Verified all 6 presets (`LogsControllerIntegrationTest`, live `8001`) | COMPLETE |
| `POST /api/logs/upload` | `LogsController.uploadLog(file)` | Verified `.txt`/`.csv`, path sanitize, `.exe` (`415`), empty/NUL (`400`), `>5MB` (`413`), live upload | COMPLETE |
| `POST /api/logs/analyze` | `LogsController.analyzeLog(request)` | Verified presets (`hana_db`, `sm59_rfc`, `dev_w0`) + raw content | COMPLETE |
| `GET /api/logs/history` | `LogsController.getHistory()` | Verified newest-first SQLite listing (`LogsControllerIntegrationTest`, live `8001`) | COMPLETE |
| `GET /api/logs/history/{id}` | `LogsController.getDetail(id, severity, search)` | Verified filter + `404 LOG_ANALYSIS_NOT_FOUND` | COMPLETE |
| `GET /api/logs/history/{id}/export` | `LogsController.exportAnalysis(id, format)` | Verified CSV (`Commons CSV`) & JSON downloads + `Content-Disposition` | COMPLETE |
| `GET /api/ai/cases` | `AiController.getCases()` | Verified all 9 SAP Basis KB cases (`AiTroubleshooterServiceTest`, live `8001`) | COMPLETE |
| `POST /api/ai/troubleshoot` | `AiController.troubleshoot(request)` | Verified `rule_based` (`9` cases + triage), mocked OpenAI + fallback | COMPLETE |
| `GET /api/automation/scripts` | `AutomationController.getScripts()` | Verified `SCR-01`–`SCR-04` metadata & latest run status | COMPLETE |
| `POST /api/automation/execute` | `AutomationController.execute(request)` | Verified `SCR-01`–`SCR-04`, timeout safety, & `400 DISALLOWED_SCRIPT_ID` | COMPLETE |
| `GET /api/automation/history` | `AutomationController.getHistory(limit)` | Verified SQLite persistence & limit (`1..100`) | COMPLETE |
| `GET /api/alerts` | `AlertsSettingsController.getUnifiedAlerts(source, limit)` | Verified `HYBRID` filter across `REAL_WINDOWS_DATA` & `SIMULATED_DATA` | COMPLETE |
| `GET /api/settings` | `AlertsSettingsController.getSettings()` | Verified defaults + `openai_configured` (no secrets leaked) | COMPLETE |
| `PUT /api/settings` | `AlertsSettingsController.updateSettings(request)` | Verified SQLite update + `422` validation (`50–95`, polling `5/10/30`) | COMPLETE |
| `GET /api/reports` | `ReportsController.listReports(category)` | Verified all 6 consolidated reports from SQLite | COMPLETE |
| `POST /api/reports/generate` | `ReportsController.generateReport(request)` | Verified timestamped `RPT-*` snapshot generation | COMPLETE |
| `GET /api/reports/{id}/export` | `ReportsController.exportReport(id, format)` | Verified CSV & JSON exports + `404 REPORT_NOT_FOUND` | COMPLETE |

---

## 2. Database Models, Services & Features Parity

| Original Python Component | Java Spring Boot Replacement | Verification Evidence | Status |
| :--- | :--- | :--- | :--- |
| 7 SQLAlchemy models (`SystemMetrics`, `Alerts`, `LogAnalysis`, `LogEntries`, `BackgroundJobHistory`, `AutomationHistory`, `ApplicationSettings`) | 7 JPA entities + 7 Spring Data repositories + `SqliteTimestampConverter` (`ddl-auto=none`, WAL & `foreign_keys=ON`) | `ExistingDatabaseReadOnlyIntegrationTest` against live `../backend/data/sap_ops.db` + `TempDatabaseRepositoryIntegrationTest` | COMPLETE |
| `windows_monitor.py` (`psutil`) | `WindowsMonitorService` (`oshi-core:6.6.5`) | CPU/per-core/RAM/Disk/Processes/Uptime verified live; OSHI `OSService` lacks SCM `start_type` | PARTIAL |
| `sap_provider.py` + `sap_simulator.py` + `scenarios.py` | `SapProvider` + `SimulatedSapProvider` + `SapScenarioCatalog` + `SapSimulatorService` | All 5 scenarios, 14 WPs, SM37 jobs, 6 SM59 RFCs, alerts verified | COMPLETE |
| `log_analyzer.py` + `security.py` + 6 sample logs | `LogAnalyzerService` + `UploadValidator` + bundled `sample_logs/` + filesystem dir | All 6 presets, CSV/pipe parsing, upload security checks verified | COMPLETE |
| `ai_troubleshooter.py` (`AI_KNOWLEDGE_BASE` + `httpx`) | `AiTroubleshooterService` + `AiKnowledgeBase` + `RestClient` | All 9 KB cases + `GENERAL_BASIS_TRIAGE` + `MockRestServiceServer` OpenAI & fallback verified | COMPLETE |
| `automation_service.py` + `validate_script_id` | `AutomationService` + `ScriptAllowlistValidator` (`SCR-01`–`SCR-04`) | Allowlist, timeout protection, failure persistence verified | COMPLETE |
| `reports_service.py` & `settings_service.py` | `ReportsService`, `AlertService`, `SettingsService` | All 6 reports, CSV/JSON exports, alerts & settings validation verified | COMPLETE |
| All 31 React `platformApi.js` endpoints + `npm run build` | Configured `VITE_API_BASE_URL=http://localhost:8000` + Vite `/api` proxy in `vite.config.js` | `npm run build` passed + all 31 endpoints + CORS verified live on `8001`/`5173` | COMPLETE |
| Live desktop Chrome browser walkthrough across all 11 UI pages | React 19 UI (`http://localhost:5173/`) connected to Java Spring Boot (`port 8000`) | User confirmed manual browser verification passed across all 11 pages; all 31 HTTP contracts & CORS also verified | COMPLETE |

---

## 3. Cutover Checklist Completed in Phase 7

1. **Checkpoint Commit:** Committed Phases 1–6 (`1c0ada4`) on `spring-boot-migration` prior to deleting any Python files.
2. **Database Relocation:** WAL-checkpointed `backend/data/sap_ops.db` (`PRAGMA wal_checkpoint(TRUNCATE)`), backed up externally, copied to `backend-java/data/sap_ops.db`, and verified identical `SHA-256` (`5cc019283f222c347970eee059125300724bedef1ed01f34c3f7b57159930204`), schema, indexes, and row counts.
3. **Standalone Persistence Default:** Updated `app.monitoring.persist-snapshots=${INFRA_PERSIST_SNAPSHOTS:true}` and `app.database.path=${SAP_OPS_DB_PATH:./data/sap_ops.db}` in `backend-java/src/main/resources/application.properties`.
4. **Python Removal:** Deleted `backend/` and updated `README.md`, `docs/INSTALLATION.md`, `.gitignore`, and stale frontend labels.
5. **Known Minor Differences Retained:**
   * **Swagger UI (`/docs`, `/openapi.json`):** `springdoc-openapi` remains omitted (`MISSING`); Actuator `/actuator/health` and `/actuator/info` are exposed, and the React UI does not depend on `/docs`.
   * **Windows Service Startup Mode:** OSHI `6.6.5` `OSService` reports `name`, `state`, and `processID`, mapping `start_type` transparently to `"N/A (OSHI)"` (`PARTIAL`).
