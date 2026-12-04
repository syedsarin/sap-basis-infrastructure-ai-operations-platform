# User Guide (All 11 Modules)

This guide explains how to use each page of the **SAP Basis Infrastructure & AI Operations Platform**.

---

## 1. Dashboard Overview (`/`)
* **Hybrid View (`HYBRID LAB VIEW`):** Shows **REAL WINDOWS DATA** KPIs (Windows CPU, Memory, Disk, Uptime, top 4 Windows services, and Recharts CPU/RAM/Disk spark charts) side-by-side with **SIMULATED DATA** SAP S/4HANA `S4H` health indicators (`SM50`, `SM37`, `SM59`, HANA DB).
* Use the **Auto (`10s`)** button in the welcome bar to toggle automatic polling, or switch the active SAP simulation scenario directly from the right-hand card.
* Click **Diagnose** on any alert to jump straight to the AI Troubleshooting Assistant preloaded with that error signature.

## 2. Infrastructure Monitoring (`/infrastructure`)
* **100% `REAL WINDOWS DATA`** via `psutil`.
* Toggle **1H / 6H / 24H** timeframes to inspect historical CPU and RAM utilization stored in SQLite (`system_metrics`).
* Inspect all fixed logical disk volumes (`C:\`, `D:\`, etc.), filter **Windows Services**, and search **Running Windows Processes** by name.

## 3. SAP Environment Simulator (`/simulator`)
* **100% `SIMULATED DATA`** (no live SAP server connected).
* Switch between **5 operational scenarios**:
  1. `Healthy System`
  2. `High Work Process Load`
  3. `Database Performance Issue`
  4. `Application Server Issue`
  5. `RFC Connection Failure`
* Scenario selection persists in SQLite (`application_settings`) and updates Overview, SM50, SM37, SM59, and active SAP alerts consistently.

## 4. Work Process Monitor — SM50 (`/work-processes`)
* Inspects simulated `DIA`, `BTC`, `UPD`, `SPO`, and `ENQ` work processes.
* Filter by **Type** (`ALL`, `DIA`, `BTC`, `UPD`, `SPO`, `ENQ`) or **Status** (`ALL`, `RUNNING`, `WAITING`, `PRIV`, `ON HOLD`), or click a summary card.

## 5. Background Jobs — SM37 (`/background-jobs`)
* Tracks simulated SAP batch jobs across `Scheduled`, `Released`, `Active`, `Finished`, and `Cancelled` statuses.
* Search by job name, ID, or initiating user. Click **AI Root Cause** on cancelled jobs to analyze error details, or **Job Log** to view simulated spool/job output.

## 6. RFC Connections — SM59 (`/rfc-connections`)
* Lists simulated ABAP (`3`), TCP/IP (`T`), and HTTP (`G`) RFC destinations.
* Click **Test Connection** to run a simulated RFC ping (never opens real external SAP sockets). Click **AI Fix** on failed destinations to troubleshoot gateway timeouts.

## 7. SAP Log Analyzer (`/log-analyzer`)
* **Upload your own log:** Click **Browse Local File** to select a `.log`, `.txt`, or `.csv` file (max 5 MB), preview its lines, and click **Analyze**.
* **Or analyze built-in samples (`SIMULATED DATA`):** Click any of the 6 presets (`dev_w0`, `SM21`, `ST22`, `SM37`, `HANA DB`, `SM59 .csv`).
* View severity cards (`LINES`, `CRITICAL`, `ERRORS`, `WARNINGS`, `INFO`), **Main Detected SAP Error Patterns**, **Advisory Root Causes**, filterable **Log Entries**, and **Saved Log Analysis History** in SQLite.
* Click **Export CSV** or **Export JSON** to download real analysis data.

## 8. AI Troubleshooting Assistant (`/ai-troubleshooting`)
* **Badge: `AI ADVISORY`** — always requires human Basis verification.
* Paste an ABAP short dump, SM21 message, or HANA SQL error (or click a sample KB chip) and click **Analyze Incident**.
* Reviews simple-language explanation, **Observed Facts** vs **Possible Root Causes**, **Potential Impact**, **Investigation Steps**, **Safe Corrective Actions**, **Suggested T-Codes (with relevance)**, and an interactive **Verification Checklist**.

## 9. Automation Center (`/automation`)
* Executes only **4 predefined allowlisted scripts**:
  * `SCR-01`: Windows Infrastructure Health Check (`REAL WINDOWS DATA`)
  * `SCR-02`: Windows Resource Monitoring (`REAL WINDOWS DATA`)
  * `SCR-03`: Windows Process and Service Monitoring (`REAL WINDOWS DATA`)
  * `SCR-04`: SAP Log Analysis on a built-in sample preset (`SIMULATED DATA`)
* Click **Execute** to run, view the **Latest Execution Result**, inspect **Execution History (SQLite Persisted)**, or open the dark console via **View Output** / **Console**.

## 10. Consolidated Reports (`/reports`)
* Provides 6 consolidated report categories generated directly from SQLite tables (`Windows Infrastructure Report`, `SAP Environment Report`, `SAP Log Analysis Report`, `AI Troubleshooting Report`, `Alerts Report`, `Automation Execution Report`).
* Filter by category, click **+ Generate Snapshot** to create a timestamped snapshot, click **Inspect** to preview persisted JSON records, and click **CSV** or **JSON** to download real export files.

## 11. Settings (`/settings`)
* Configure your local host display label, auto-refresh polling interval (`5s`, `10s`, `30s`), and CPU / RAM / Disk warning thresholds (`50%–95%`).
* Shows read-only AI Engine Status (`Rule-Based Fallback Active` or `OpenAI API Configured (backend/.env)`) without exposing any secret keys.
