# API Reference

**Base URL:** `http://127.0.0.1:8000`
**Swagger UI:** `http://127.0.0.1:8000/docs`
**OpenAPI Schema:** `http://127.0.0.1:8000/openapi.json`

---

## Health & Platform
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/` | Root metadata and docs link |
| `GET` | `/api/health` | Backend runtime, Python version, OS, and SQLite DB check |

## Windows Infrastructure Monitoring (`REAL_WINDOWS_DATA`)
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/infrastructure/overview` | Live CPU, RAM, primary disk, uptime, boot time; persists `SystemMetrics` and evaluates threshold alerts |
| `GET` | `/api/infrastructure/cpu?range=1H\|6H\|24H` | Live CPU %, per-core %, and SQLite historical points |
| `GET` | `/api/infrastructure/memory?range=1H\|6H\|24H` | Live RAM GB/% and SQLite historical points |
| `GET` | `/api/infrastructure/disk` | All accessible local fixed partitions (`C:\`, `D:\`, etc.) |
| `GET` | `/api/infrastructure/processes?search=&limit=50` | Running OS processes sorted by memory/CPU (`limit` 1–200) |
| `GET` | `/api/infrastructure/services?search=&status=` | Windows OS services via `psutil.win_service_iter()` |

## SAP Environment Simulator (`SIMULATED_DATA`)
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/sap/simulator/overview` | Simulated `S4H` overview, instances, HANA memory, software components, and scenarios |
| `POST` | `/api/sap/simulator/scenario` | Switch scenario (`healthy`, `high_wp_load`, `db_performance`, `app_server_issue`, `rfc_failure`); persists in SQLite |
| `GET` | `/api/sap/simulator/work-processes?type=&status=` | Simulated `SM50` table (`DIA`, `BTC`, `UPD`, `SPO`, `ENQ`) |
| `GET` | `/api/sap/simulator/background-jobs?status=` | Simulated `SM37` jobs (`Scheduled`, `Released`, `Active`, `Finished`, `Cancelled`) |
| `GET` | `/api/sap/simulator/rfc-connections` | Simulated `SM59` RFC destinations |
| `POST` | `/api/sap/simulator/rfc-connections/{name}/test` | Simulated `SM59` connection ping test |
| `GET` | `/api/sap/simulator/alerts?include_resolved=` | Simulated SAP alerts persisted in SQLite |

## SAP Log Analyzer
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/logs/presets` | List 6 built-in simulated SAP sample logs |
| `POST` | `/api/logs/upload` | Validate (`.log`, `.txt`, `.csv`, <= 5 MB) & parse uploaded log, persist to SQLite |
| `POST` | `/api/logs/analyze` | Analyze a built-in preset or raw log text, persist to SQLite |
| `GET` | `/api/logs/history` | List saved log analyses ordered newest first |
| `GET` | `/api/logs/history/{analysis_id}?severity=&search=` | Inspect saved log entries with filters |
| `GET` | `/api/logs/history/{analysis_id}/export?format=csv\|json` | Download saved analysis as CSV or JSON |

## AI Troubleshooting Assistant (`AI_ADVISORY`)
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/ai/cases` | List 9 built-in SAP Basis knowledge base signatures |
| `POST` | `/api/ai/troubleshoot` | Diagnose error using OpenAI (if configured) or rule-based fallback |

## Automation Center (Allowlisted Scripts Only)
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/automation/scripts` | List `SCR-01`..`SCR-04` and latest run status |
| `POST` | `/api/automation/execute` | Execute allowlisted `script_id` (optional `preset_id` for `SCR-04`), persist to SQLite |
| `GET` | `/api/automation/history?limit=20` | List persisted automation execution history |

## Consolidated Reports, Alerts & Settings
| Method | Path | Purpose |
| :--- | :--- | :--- |
| `GET` | `/api/reports?category=ALL\|...` | List 6 consolidated SQLite reports |
| `POST` | `/api/reports/generate` | Generate a timestamped snapshot report |
| `GET` | `/api/reports/{report_id}/export?format=csv\|json` | Download real report records as CSV or JSON |
| `GET` | `/api/alerts?source=&limit=` | Unified `REAL_WINDOWS_DATA` + `SIMULATED_DATA` alerts |
| `GET` | `/api/settings` | Non-secret settings + `openai_configured` boolean |
| `PUT` | `/api/settings` | Validate & update thresholds, polling interval, and host label |
