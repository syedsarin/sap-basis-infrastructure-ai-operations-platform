# Testing Guide

## 1. Automated Backend Test Suite (`pytest` + `FastAPI TestClient`)

All backend tests run against an isolated temporary SQLite database configured in `backend/tests/conftest.py`, ensuring `backend/data/sap_ops.db` is never polluted by test data.

```powershell
cd "<project-root>\backend"
.\.venv\Scripts\python.exe -m pytest -v
```

### Test Files & Coverage (25 Tests)
* **`tests/test_health.py`:** Root `/` and `/api/health` SQLite connectivity check.
* **`tests/test_database.py`:** Schema creation (all 7 tables), CRUD, cascade deletes (`LogAnalysis` → `LogEntries`), SQLite `CheckConstraint` validation, and simulated backend restart persistence.
* **`tests/test_infrastructure.py`:** Mocked `psutil` tests for `/overview`, `/cpu`, `/memory`, `/disk`, `/processes`, `/services`, deduplicated threshold alerts, auto-resolution, `AccessDenied` / unsupported service handling, and query validation.
* **`tests/test_sap_simulator.py`:** `S4H` overview fields, all 5 scenario switches & cross-view consistency, `ENQ` & status filters, all 5 SM37 statuses, SM59 ping & 404, alert deduplication & resolution on `healthy`, and SQLite restart persistence.
* **`tests/test_logs.py`:** All 6 built-in presets, `.log`/`.txt`/`.csv` uploads, invalid extension (`415`), empty (`400`), binary (`400`), neutral unknown lines classified as `INFO`, SQLite history, and CSV/JSON exports.
* **`tests/test_ai.py`:** 9 KB sample signatures, rule-based fallback, observed facts vs. possible root causes, OpenAI config & mocked network fallback, and input validation.
* **`tests/test_automation_reports_settings.py`:** `SCR-01`..`SCR-04` execution, invalid script ID rejection (`400`), safe failure handling, 6 consolidated report categories, CSV/JSON exports, alerts, and settings validation.

---

## 2. Frontend Production Build Verification

```powershell
cd "<project-root>\frontend"
npm run build
```

---

## 3. Manual End-to-End Verification Checklist

1. Open **http://127.0.0.1:8000/docs** and verify all endpoint groups load cleanly.
2. Open **http://localhost:5173/** and verify:
   * Sidebar navigation and browser **Back / Forward** work across all 11 routes.
   * **Overview** & **Infrastructure Monitoring** display real Windows CPU, RAM, Disk, Uptime, Services, and Processes matching Windows Task Manager (`Ctrl+Shift+Esc`) and `Get-PSDrive C, D`.
   * **SAP Environment Simulator** switches all 5 scenarios (`Healthy System` resolves simulated alerts).
   * **Work Process Monitor (`SM50`)**, **Background Jobs (`SM37`)**, and **RFC Connections (`SM59`)** filters and `Test Connection` work cleanly.
   * **SAP Log Analyzer** uploads `.log`/`.txt`/`.csv` files, previews lines, saves history to SQLite, and downloads real CSV/JSON files.
   * **AI Troubleshooting** displays `AI ADVISORY` badge, T-code relevance, and verification checklist.
   * **Automation Center** executes `SCR-01`–`SCR-04`, prevents double-clicks while running, and refreshes SQLite execution history.
   * **Reports** previews persisted records and downloads real `.csv` and `.json` files across all 6 categories.
   * **Settings** persists thresholds and polling interval across page reloads.
