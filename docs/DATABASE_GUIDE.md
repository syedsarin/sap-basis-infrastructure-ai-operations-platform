# Database Guide (SQLite & SQLAlchemy 2.0)

* **Database Engine:** SQLite 3 (WAL mode + `PRAGMA foreign_keys=ON`)
* **File Path:** `<project-root>\backend\data\sap_ops.db`
* **Initialization Script:** `backend/scripts/init_db.py` (also runs automatically on FastAPI startup via `lifespan`)

---

## Tables Overview (7 Models)

1. **`system_metrics` (`SystemMetrics`):** Stores timestamped `REAL_WINDOWS_DATA` snapshots (`hostname`, `cpu_percent`, `memory_percent`, `memory_used_gb`, `memory_total_gb`, `disk_percent`, `disk_used_gb`, `disk_free_gb`, `uptime_seconds`, `recorded_at`).
2. **`alerts` (`Alerts`):** Stores deduplicated `REAL_WINDOWS_DATA` threshold alerts and `SIMULATED_DATA` SAP scenario alerts (`source_type`, `severity`, `category`, `title`, `message`, `error_code`, `is_resolved`, `created_at`).
3. **`log_analyses` (`LogAnalysis`):** Stores metadata, severity counts, `log_category`, `provenance`, `ai_source`, `detected_issues_json`, `root_cause_suggestions_json`, and `recommended_actions_json`.
4. **`log_entries` (`LogEntries`):** Child table linked via `ForeignKey("log_analyses.id", ondelete="CASCADE")` storing `line_number`, `entry_timestamp`, `component`, `severity`, `error_code`, `pattern_category`, and `message`.
5. **`background_job_history` (`BackgroundJobHistory`):** Persists simulated `SM37` jobs (`job_id`, `job_name`, `start_condition`, `scheduled_start`, `start_time`, `end_time`, `duration`, `status`, `initiator`, `wp_id`, `error_details`, `is_simulated`).
6. **`automation_history` (`AutomationHistory`):** Audit trail for allowlisted `SCR-01`–`SCR-04` runs (`script_id`, `script_name`, `source_type`, `status`, `duration_seconds`, `output`, `error_message`, `executed_at`).
7. **`application_settings` (`ApplicationSettings`):** Singleton configuration row (`id=1`) with SQLite `CheckConstraint` (`50–95%`) on warning thresholds (`host_label`, `polling_interval_seconds`, `cpu_warn_threshold`, `ram_warn_threshold`, `disk_warn_threshold`, `default_sap_scenario`, `updated_at`).

---

## Migrations & Non-Secret Policy

* `apply_lightweight_migrations()` in `backend/app/core/database.py` inspects existing columns via `sqlalchemy.inspect()` and adds missing columns idempotently with `ALTER TABLE ... ADD COLUMN`—never deleting or resetting existing records.
* Passwords, SAP credentials, and `OPENAI_API_KEY` are **never** stored in SQLite.
