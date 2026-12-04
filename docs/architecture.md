# Stage 3: System Architecture

**Project:** SAP Basis Infrastructure & AI Operations Platform
**Workspace Root:** `<project-root>` (placed on `D:` drive during local Windows setup)
**Design Reference:** [`docs/mockup-analysis.md`](./mockup-analysis.md) and [`mockup/sap_basis_infrastructure_ai_operations_platform.tsx`](../mockup/sap_basis_infrastructure_ai_operations_platform.tsx) (unmodified)

---

## 1. High-Level Architecture

The platform runs locally on Windows 11 with a strict separation between the presentation layer (React), API/orchestration layer (FastAPI), domain services (real Windows monitoring, SAP simulator, log analyzer, AI troubleshooting, allowlisted automation), and persistence layer (SQLite via SQLAlchemy).

```text
+-------------------------------------------------------------------------+
|               REACT + VITE + TAILWIND CSS v4 FRONTEND                   |
|                 http://localhost:5173 (D:\...\frontend)                 |
|  - Reusable Shell: Sidebar (11 pages), TopHeader, Toast, ConsoleModal   |
|  - Badges: REAL WINDOWS DATA (Blue) vs SIMULATED DATA (Amber)           |
|  - Charts: Recharts (AreaChart / ResponsiveContainer) + Lucide Icons    |
|  - API Client: src/api/client.js with loading, error, and retry states  |
+------------------------------------+------------------------------------+
                                     | HTTP / JSON (CORS restricted)
                                     v
+-------------------------------------------------------------------------+
|                  PYTHON FASTAPI BACKEND (PORT 8000)                     |
|                    http://127.0.0.1:8000 (D:\...\backend)               |
|  - app/api/        : REST endpoints & Pydantic request validation       |
|  - app/core/       : .env config, SQLAlchemy engine/session, exceptions |
|  - app/schemas/    : Typed Pydantic input/output contracts              |
|                                                                         |
|  +-----------------------------+   +---------------------------------+  |
|  |   REAL WINDOWS SERVICES     |   |    SAP PROVIDER INTERFACE       |  |
|  | windows_monitor.py (psutil) |   |  SapProvider (Abstract Base)    |  |
|  | - Live CPU, RAM, Disk       |   |   ├── SimulatedSapProvider      |  |
|  | - Running OS Processes      |   |   │   (Active: S4H Simulator)   |  |
|  | - Windows Services          |   |   └── FutureRealSapProvider     |  |
|  | - Uptime & Threshold Alerts |   |       (SAPControl / RFC / OData)|  |
|  +-----------------------------+   +---------------------------------+  |
|  +-----------------------------+   +---------------------------------+  |
|  |   LOG ANALYZER SERVICE      |   |  AI TROUBLESHOOTING SERVICE     |  |
|  | - Secure .log/.txt upload   |   |  - Rule-based Basis KB (Default)|  |
|  | - INFO/WARN/ERR/CRIT parser |   |  - Optional OpenAI via .env     |  |
|  | - History & CSV/JSON export |   |  - Verification checklist       |  +
|  +-----------------------------+   +---------------------------------+  |
|  +-------------------------------------------------------------------+  |
|  |                  SAFE AUTOMATION & REPORTS SERVICE                |  |
|  |  - Strict Script ID allowlist (SCR-01..SCR-04) — no shell input   |  |
|  |  - Persisted execution history & downloadable CSV/JSON reports    |  |
|  +-------------------------------------------------------------------+  |
+------------------------------------+------------------------------------+
                                     | SQLAlchemy 2.0 ORM
                                     v
+-------------------------------------------------------------------------+
|             SQLITE DATABASE (D:\...\backend\data\sap_ops.db)            |
|  SystemMetrics | Alerts | LogAnalysis | LogEntries |                    |
|  BackgroundJobHistory | AutomationHistory | ApplicationSettings         |
+-------------------------------------------------------------------------+
```

---

## 2. Directory & Module Architecture (D: Drive Only)

All source code, virtual environments (`backend/.venv`), Node dependencies (`frontend/node_modules`), uploaded logs (`backend/uploads`), and SQLite storage (`backend/data/sap_ops.db`) remain inside `<project-root>\`.

### 2.1 Frontend Structure (`frontend/src/`)
Preserves the exact visual design, Tailwind tokens, sidebar groups, and 11 pages from the Gemini mockup while modularizing the single-file prototype:

```text
frontend/src/
├── api/
│   └── client.js                  # Fetch wrapper, base URL, error normalization
├── components/
│   ├── layout/
│   │   ├── Sidebar.jsx            # Fixed dark navy rail (#0F172A), 4 nav groups, T-code badges
│   │   ├── TopHeader.jsx          # Sticky white bar, provenance legend, alerts bell, host pill
│   │   └── AppShell.jsx           # Responsive shell + context banner + toast + modals
│   ├── common/
│   │   ├── DataSourceBadge.jsx    # REAL WINDOWS DATA (blue) / SIMULATED DATA (amber) / HYBRID
│   │   ├── StatusPill.jsx         # Semantic status pills (emerald/amber/rose/sky)
│   │   ├── SectionHeader.jsx      # Page title, badge, subtitle, right action slot
│   │   ├── KpiCard.jsx            # Standardized metric card with progress bar
│   │   ├── MetricAreaChart.jsx    # Recharts AreaChart styled to match mockup SparkAreaChart
│   │   ├── LoadingState.jsx       # Skeleton/spinner cards & table placeholders
│   │   ├── ErrorBanner.jsx        # Non-blocking error display with Retry action
│   │   ├── EmptyState.jsx         # Empty table/filter state
│   │   ├── ConsoleModal.jsx       # Terminal-style script output modal
│   │   └── ToastNotification.jsx  # Bottom-right transient feedback toast
├── pages/                         # 11 pages matching mockup 1:1
│   ├── OverviewPage.jsx
│   ├── InfrastructurePage.jsx
│   ├── SimulatorPage.jsx
│   ├── WorkProcessesPage.jsx
│   ├── BackgroundJobsPage.jsx
│   ├── RfcConnectionsPage.jsx
│   ├── LogAnalyzerPage.jsx
│   ├── AiTroubleshootingPage.jsx
│   ├── AutomationCenterPage.jsx
│   ├── ReportsPage.jsx
│   └── SettingsPage.jsx
├── App.jsx                        # Page state/routing, shared simulator scenario & AI jump handler
└── main.jsx
```

### 2.2 Backend Structure (`backend/app/`)
```text
backend/
├── .venv/                         # Isolated Python 3.11.9 venv on D: drive
├── .env                           # Local runtime config (ignored by git)
├── .env.example                   # Safe template without secrets
├── data/                          # SQLite database (sap_ops.db)
├── sample_logs/                   # Realistic SAP-style .log/.txt sample files
├── uploads/                       # Validated uploaded logs (UUID-prefixed filenames)
├── scripts/                       # Predefined automation script definitions/metadata
├── tests/                         # pytest + FastAPI TestClient suites
└── app/
    ├── main.py                    # FastAPI factory, CORS, global exception handlers
    ├── core/
    │   ├── config.py              # Pydantic Settings reading backend/.env
    │   ├── database.py            # SQLAlchemy engine, SessionLocal, init_db(), get_db()
    │   └── security.py            # Upload sanitization, allowlist validation, secret redaction
    ├── models/                    # SQLAlchemy ORM models (7 tables)
    ├── schemas/                   # Pydantic v2 request/response contracts
    ├── services/
    │   ├── windows_monitor.py     # Real Windows 11 monitoring via psutil & Windows services
    │   ├── sap_provider.py        # Abstract SapProvider interface + provider factory
    │   ├── log_analyzer.py        # Log parsing, severity classification, CSV/JSON export
    │   ├── ai_troubleshooter.py   # Rule-based Basis KB + optional OpenAI API integration
    │   ├── automation_service.py  # Allowlisted script runner + AutomationHistory persistence
    │   └── reports_service.py     # Report aggregation & CSV/JSON export builder
    ├── simulator/
    │   ├── scenarios.py           # 4 interactive SAP Basis scenarios (Normal, High DIA, DB Lock, RFC Timeout)
    │   └── sap_simulator.py       # SimulatedSapProvider implementing SapProvider
    └── api/
        ├── health.py
        ├── infrastructure.py
        ├── sap_simulator.py
        ├── logs.py
        ├── ai.py
        ├── automation.py
        ├── reports.py
        ├── alerts.py
        └── settings.py
```

---

## 3. Separation of Real vs. Simulated Services & Future SAP Interface

### 3.1 Real Windows Monitoring (`services/windows_monitor.py`)
* Uses `psutil` and safe Windows-supported queries (`psutil.win_service_iter()` / `psutil.win_service_get()`, `psutil.cpu_percent()`, `psutil.virtual_memory()`, `psutil.disk_partitions()`, `psutil.disk_usage()`, `psutil.process_iter()`, `psutil.boot_time()`, `socket.gethostname()`, `platform`).
* **Never** calls or reads from `app/simulator/`.
* **Never** returns hardcoded fake telemetry values; if a Windows permission restricts an individual process/service field (e.g., `AccessDenied`), it handles it gracefully and reports real accessible metrics.
* Persists metric snapshots (`SystemMetrics`) and threshold breaches (`Alerts`) into SQLite.

### 3.2 SAP Provider Interface (`services/sap_provider.py` + `simulator/sap_simulator.py`)
To ensure simulated SAP telemetry can later be replaced by an authorized real SAP integration without rewriting API routes, database logic, or React pages, all SAP endpoints interact with a Python abstract interface:

```python
class SapProvider(ABC):
    @property
    @abstractmethod
    def is_simulated(self) -> bool: ...

    @abstractmethod
    def get_overview(self) -> dict: ...

    @abstractmethod
    def get_work_processes(self, wp_type: str | None = None, status: str | None = None) -> list[dict]: ...

    @abstractmethod
    def get_background_jobs(self, status: str | None = None) -> list[dict]: ...

    @abstractmethod
    def get_rfc_connections(self) -> list[dict]: ...

    @abstractmethod
    def test_rfc_connection(self, destination_name: str) -> dict: ...

    @abstractmethod
    def get_alerts(self) -> list[dict]: ...
```

* **Current Implementation:** `SimulatedSapProvider` (`is_simulated = True`) driven by `SAP_PROVIDER_MODE=simulator`.
* **Future Integration Path:** An authorized `SapControlProvider` / `PyRfcProvider` / `ODataProvider` can implement `SapProvider` (`is_simulated = False`) using `SAPControl` SOAP (`WPList`, `GetSystemInstanceList`), SAP NetWeaver RFC (`RFC_READ_TABLE` / `BAPI_XBP_JOB_SELECT`), or SAP Gateway OData—requiring live SAP host credentials, SAP NetWeaver RFC SDK, and Basis authorizations. No fake SAP connection claims are made while running in simulator mode.

---

## 4. Security, AI Fallback & Safe Execution Controls

### 4.1 Optional OpenAI Integration with Rule-Based Fallback
* `OPENAI_API_KEY` is read **only** from `backend/.env` via `pydantic-settings`.
* It is **never** stored in SQLite (`ApplicationSettings`), **never** returned in `GET /api/settings`, and **never** bundled into `frontend/`.
* When `OPENAI_API_KEY` is empty or unavailable (or if the OpenAI request fails/times out), `ai_troubleshooter.py` automatically runs the built-in **Rule-Based SAP Basis Troubleshooting Engine**, returning structured explanations, ranked root causes, step-by-step runbooks, T-codes, and a verification checklist.
* Every AI response includes a clear `verification_required: true` flag and advisory banner stating that recommendations must be verified by an administrator before applying changes in SAP.

### 4.2 Secure File Upload Validation (`log_analyzer.py` + `core/security.py`)
1. **Extension allowlist:** Only `.log` and `.txt` files are accepted (HTTP `415` otherwise).
2. **Size limit:** Maximum `5 MB` per upload (configurable; HTTP `413` if exceeded).
3. **Filename sanitization:** Strip directory components (`Path(filename).name`), reject null bytes/traversal, and store under `backend/uploads/` using a UUID-prefixed safe name.
4. **Content validation:** Verify content is decodable text (UTF-8 / Latin-1 fallback) and reject binary payloads disguised with `.log`/`.txt` extensions (HTTP `400`).

### 4.3 Allowlisted Automation Execution (`automation_service.py`)
* The frontend **never** sends shell commands, file paths, or script bodies—only a `script_id` (`SCR-01`, `SCR-02`, `SCR-03`, `SCR-04`).
* The backend maps each `script_id` in an immutable Python dictionary (`ALLOWED_AUTOMATION_SCRIPTS`) to an audited internal Python handler:
  * `SCR-01`: Real Windows System Health & PerfMon Check (`windows_monitor` snapshot + service check)
  * `SCR-02`: Real Windows CPU & Memory Threshold Diagnostic (`psutil` real-time breakdown)
  * `SCR-03`: Real Windows Disk Space & Free Capacity Check (`psutil` partitions + `D:` / `C:` check)
  * `SCR-04`: SAP Sample / Latest Log Analysis Execution (`log_analyzer` scan on `sample_logs/`)
* `subprocess(..., shell=True)` is **strictly prohibited** across the entire codebase.

---

## 5. Configuration, CORS & Error Handling Standards

* **CORS:** Restricted via `CORS_ORIGINS` in `backend/.env` (default: `http://localhost:5173,http://127.0.0.1:5173`).
* **Standard Error Envelope:** All FastAPI `HTTPException`, Pydantic `422` validation errors, and unexpected `500` errors return structured JSON:
  ```json
  {
    "error": {
      "code": "INVALID_FILE_TYPE",
      "message": "Only .log and .txt files are supported.",
      "details": null
    },
    "timestamp": "2026-12-03T17:15:00Z"
  }
  ```
* **Frontend Loading & Error States:** Every page uses shared `LoadingState` skeletons while awaiting FastAPI responses and `ErrorBanner` with a `Retry` button if the backend is unreachable or returns an error—keeping navigation responsive even if one panel fails.
