# Stage 3: Frontend-to-Backend API Contracts

**Base URL:** `http://127.0.0.1:8000`
**Interactive Docs:** `http://127.0.0.1:8000/docs` (Swagger UI) & `/redoc`
**Content-Type:** `application/json` (except `multipart/form-data` for file upload and `text/csv` / `application/json` for downloads)

---

## 1. Standard Response Conventions & Error Handling

### 1.1 Provenance Envelope Field
Every domain payload explicitly declares its data provenance:
* `data_source`: `"REAL_WINDOWS_DATA"` | `"SIMULATED_DATA"` | `"HYBRID"` | `"SYSTEM"`
* `is_simulated`: `boolean` (`false` for Windows endpoints, `true` for SAP Simulator endpoints)

### 1.2 Standard Error Envelope
| HTTP Status | Code | When Used |
| :--- | :--- | :--- |
| `400` | `BAD_REQUEST` | Invalid text encoding, unsupported scenario key, or malformed parameters |
| `404` | `NOT_FOUND` | Unknown log analysis ID, report ID, or RFC destination |
| `413` | `FILE_TOO_LARGE` | Uploaded log exceeds 5 MB limit |
| `415` | `UNSUPPORTED_MEDIA_TYPE` | Uploaded file extension is not `.log` or `.txt` |
| `422` | `VALIDATION_ERROR` | Pydantic request body or query validation failure |
| `500` | `INTERNAL_ERROR` | Unhandled server/database exception |

```json
{
  "error": {
    "code": "UNSUPPORTED_MEDIA_TYPE",
    "message": "Only .log and .txt files are allowed.",
    "details": null
  },
  "timestamp": "2026-12-03T17:15:00Z"
}
```

---

## 2. Page-to-Endpoint Matrix (All 11 Pages)

| # | Frontend Page | Primary API Endpoints Consumed |
| :--- | :--- | :--- |
| 1 | **Overview** | `GET /api/infrastructure/overview`, `GET /api/infrastructure/cpu`, `GET /api/infrastructure/memory`, `GET /api/infrastructure/disk`, `GET /api/infrastructure/services`, `GET /api/sap/simulator/overview`, `POST /api/sap/simulator/scenario`, `GET /api/alerts`, `GET /api/automation/history` |
| 2 | **Infrastructure Monitoring** | `GET /api/infrastructure/overview`, `GET /api/infrastructure/cpu?range=`, `GET /api/infrastructure/memory?range=`, `GET /api/infrastructure/disk`, `GET /api/infrastructure/processes`, `GET /api/infrastructure/services` |
| 3 | **SAP Environment Simulator** | `GET /api/sap/simulator/overview`, `POST /api/sap/simulator/scenario` |
| 4 | **Work Process Monitor (`SM50`)** | `GET /api/sap/simulator/work-processes?type=&status=` |
| 5 | **Background Jobs (`SM37`)** | `GET /api/sap/simulator/background-jobs?status=` |
| 6 | **RFC Connections (`SM59`)** | `GET /api/sap/simulator/rfc-connections`, `POST /api/sap/simulator/rfc-connections/{name}/test` |
| 7 | **SAP Log Analyzer** | `GET /api/logs/presets`, `POST /api/logs/upload`, `POST /api/logs/analyze`, `GET /api/logs/history`, `GET /api/logs/history/{id}`, `GET /api/logs/history/{id}/export` |
| 8 | **AI Troubleshooting** | `GET /api/ai/cases`, `POST /api/ai/troubleshoot` |
| 9 | **Automation Center** | `GET /api/automation/scripts`, `POST /api/automation/execute`, `GET /api/automation/history` |
| 10 | **Reports** | `GET /api/reports`, `POST /api/reports/generate`, `GET /api/reports/{id}/export` |
| 11 | **Settings** | `GET /api/settings`, `PUT /api/settings` |

---

## 3. Detailed Endpoint Contracts

### 3.1 Health & Platform
* **`GET /api/health`**
  Returns backend liveness, Python version, OS string, and database status.

---

### 3.2 Real Windows Infrastructure Monitoring (`/api/infrastructure/*`)
All endpoints return `"data_source": "REAL_WINDOWS_DATA"`, `"is_simulated": false`, collected live via `psutil` and persisted as snapshots in `system_metrics`.

* **`GET /api/infrastructure/overview`**
  Returns live hostname, OS release, CPU cores/threads, current CPU %, total/used/available RAM (GB & %), primary disk totals, uptime string (`Xd Yh Zm`), and active threshold alert count.
  ```json
  {
    "data_source": "REAL_WINDOWS_DATA",
    "is_simulated": false,
    "hostname": "DESKTOP-XYZ",
    "os_name": "Windows 11",
    "cpu_percent": 24.6,
    "cpu_cores_physical": 4,
    "cpu_cores_logical": 8,
    "memory_total_gb": 8.0,
    "memory_used_gb": 5.1,
    "memory_available_gb": 2.9,
    "memory_percent": 63.8,
    "disk_primary": { "mount": "C:\\", "used_gb": 110.2, "total_gb": 119.5, "free_gb": 9.3, "percent": 92.2 },
    "uptime_seconds": 43210,
    "uptime_formatted": "0d 12h 00m",
    "timestamp": "2026-12-03T17:20:00Z"
  }
  ```

* **`GET /api/infrastructure/cpu?range=1H|6H|24H`**
  Returns current CPU %, per-core breakdown, and historical SQLite series from `system_metrics` for the selected range.

* **`GET /api/infrastructure/memory?range=1H|6H|24H`**
  Returns live RAM stats (`total_gb`, `used_gb`, `available_gb`, `percent`) and historical SQLite series.

* **`GET /api/infrastructure/disk`**
  Returns all fixed local partitions (e.g., `C:\`, `D:\`) with `mount`, `fstype`, `total_gb`, `used_gb`, `free_gb`, `percent`.

* **`GET /api/infrastructure/processes?search=&limit=50`**
  Returns top running Windows processes sorted by CPU/memory (`pid`, `name`, `status`, `cpu_percent`, `memory_mb`, `username`).

* **`GET /api/infrastructure/services?search=&status=`**
  Returns Windows services via `psutil.win_service_iter()` (`name`, `display_name`, `status`, `start_type`, `pid`).

---

### 3.3 SAP Environment Simulator (`/api/sap/simulator/*`)
All endpoints return `"data_source": "SIMULATED_DATA"`, `"is_simulated": true` via `SimulatedSapProvider`.

* **`GET /api/sap/simulator/overview`**
  Returns active scenario metadata (`normal`, `high_dialog`, `db_lock`, `rfc_timeout`), SID (`S4H`), SAP release, kernel level, `ASCS00`/`PAS D00` instance statuses, HANA DB status/memory, active WP summary, failed job count, RFC summary, and `SPAM/SAINT` software components list.

* **`POST /api/sap/simulator/scenario`**
  Body: `{ "scenario_id": "high_dialog" }`
  Updates the active simulation scenario and returns the updated simulator overview.

* **`GET /api/sap/simulator/work-processes?type=ALL|DIA|BTC|UPD|SPO&status=ALL|RUNNING|WAITING|PRIV`**
  Returns `SM50`-style work process rows (`wp_no`, `type`, `pid`, `status`, `reason`, `runtime`, `cpu`, `client`, `user`, `program`, `action`) plus per-type summary counts (`DIA`, `BTC`, `UPD`, `SPO`).

* **`GET /api/sap/simulator/background-jobs?status=ALL|RUNNING|SUCCESSFUL|FAILED`**
  Returns `SM37`-style job records (`job_id`, `job_name`, `start_time`, `end_time`, `duration`, `status`, `initiator`, `wp`, `error_details`) merged/backed by `background_job_history`.

* **`GET /api/sap/simulator/rfc-connections`**
  Returns `SM59`-style destinations (`name`, `connection_type`, `destination`, `status`, `latency`, `last_checked`, `error_details`).

* **`POST /api/sap/simulator/rfc-connections/{name}/test`**
  Runs a simulated `SM59` connection test for `{name}` and returns updated status, latency, and `last_checked`.

* **`GET /api/sap/simulator/alerts`**
  Returns active simulated SAP alerts for the current scenario.

---

### 3.4 SAP Log Analyzer (`/api/logs/*`)

* **`GET /api/logs/presets`**
  Lists built-in sample SAP-style log files stored in `backend/sample_logs/` (`dev_w0.log`, `sm21_system.log`, `btc_job_errors.log`, `st22_dump.txt`).

* **`POST /api/logs/upload`**
  Accepts `multipart/form-data` (`file`), validates extension (`.log`, `.txt`), size (<= 5 MB), and text content, saves safely to `backend/uploads/`, parses entries (`INFO`, `WARNING`, `ERROR`, `CRITICAL`), saves `LogAnalysis` + `LogEntries` to SQLite, and returns the full parsed analysis object.

* **`POST /api/logs/analyze`**
  Body (either raw text or preset/upload reference):
  ```json
  {
    "source_type": "preset",
    "preset_id": "dev_w0",
    "filename": "dev_w0.log",
    "raw_content": null
  }
  ```
  Parses lines, computes severity counts + error summary, persists `LogAnalysis` + `LogEntries` to SQLite, and returns the analysis result.

* **`GET /api/logs/history`**
  Lists past log analyses from `log_analyses` ordered newest first (with counts and timestamps).

* **`GET /api/logs/history/{analysis_id}?severity=ALL|CRITICAL|ERROR|WARNING|INFO&search=`**
  Returns a stored analysis header plus filtered `log_entries`.

* **`GET /api/logs/history/{analysis_id}/export?format=csv|json`**
  Streams downloadable `.csv` (`Content-Disposition: attachment`) or `.json` report of the analyzed log.

---

### 3.5 AI Troubleshooting Assistant (`/api/ai/*`)

* **`GET /api/ai/cases`**
  Returns known sample error signatures for quick-select chips.

* **`POST /api/ai/troubleshoot`**
  Body:
  ```json
  {
    "error_text": "TSV_TNEW_PAGE_ALLOC_FAILED in ZFI_GL_EXTRACT_ALL",
    "context": "WP 3 entered PRIV mode"
  }
  ```
  Response:
  ```json
  {
    "data_source": "AI_ADVISORY",
    "engine_mode": "rule_based",
    "verification_required": true,
    "disclaimer": "AI/rule-based recommendations require verification by a qualified SAP Basis administrator before applying changes.",
    "matched_key": "TSV_TNEW_PAGE_ALLOC_FAILED",
    "title": "TSV_TNEW_PAGE_ALLOC_FAILED — Extended & Heap Memory Exhaustion",
    "explanation": "...",
    "possible_root_causes": [
      { "cause": "...", "confidence": "94%" }
    ],
    "recommended_steps": ["..."],
    "relevant_tcodes": [
      { "code": "ST22", "description": "ABAP Dump Analysis" }
    ],
    "verification_checklist": [
      "Confirm no remaining DIA processes are stuck in PRIV mode in SM50",
      "Verify host available RAM before adjusting RZ10 memory parameters"
    ]
  }
  ```
  *(Uses OpenAI API when `OPENAI_API_KEY` is configured in `backend/.env`; automatically falls back to `engine_mode: "rule_based"` if absent or unavailable.)*

---

### 3.6 Automation Center (`/api/automation/*`)

* **`GET /api/automation/scripts`**
  Lists all predefined allowlisted scripts (`SCR-01`..`SCR-04`) with description, `source_type` (`REAL_WINDOWS_DATA` or `SIMULATED_DATA`), target, and latest run status from `automation_history`.

* **`POST /api/automation/execute`**
  Body: `{ "script_id": "SCR-01" }`
  Validates `script_id` against the backend allowlist (rejects unknown IDs with HTTP `400`), executes the predefined Python function, stores output/duration/status in `automation_history`, and returns the execution record.

* **`GET /api/automation/history?limit=20`**
  Returns recent execution records from `automation_history`.

---

### 3.7 Reports, Alerts & Settings

* **`GET /api/reports?category=ALL|Infrastructure Health|SAP Simulation|Log Analysis`**
  Returns available report items generated from live SQLite snapshots, simulator summaries, log analyses, and automation history.

* **`POST /api/reports/generate`**
  Body: `{ "category": "Infrastructure Health" }` — Generates an on-demand report summary entry.

* **`GET /api/reports/{report_id}/export?format=csv|json`**
  Downloads real structured report data as `.csv` or `.json`.

* **`GET /api/alerts?source=ALL|REAL_WINDOWS_DATA|SIMULATED_DATA&limit=20`**
  Returns prioritized alerts (real Windows resource alerts from SQLite + simulated SAP alerts) for the Overview page and Header notification bell.

* **`GET /api/settings`**
  Returns persisted `ApplicationSettings` (`host_label`, `polling_interval_seconds`, `cpu_warn_threshold`, `ram_warn_threshold`, `disk_warn_threshold`, `sap_scenario_default`) plus read-only `openai_configured: boolean` (never the key value).

* **`PUT /api/settings`**
  Validates thresholds (`50–95` etc.) via Pydantic and updates `ApplicationSettings` in SQLite.
