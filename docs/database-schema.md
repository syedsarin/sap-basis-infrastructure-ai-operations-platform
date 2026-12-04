# Stage 3: SQLite Database Schema & SQLAlchemy Models

**Database Engine:** SQLite 3 (file-based, zero external DB server overhead)
**Database File Location:** `<project-root>\backend\data\sap_ops.db`
**ORM:** SQLAlchemy 2.0 (`Mapped`, `mapped_column`, `DeclarativeBase`)

---

## 1. Entity Relationship Diagram

```mermaid
erDiagram
    LOG_ANALYSES ||--o{ LOG_ENTRIES : "contains (cascade delete)"
    SYSTEM_METRICS {
        int id PK
        string hostname
        float cpu_percent
        float memory_percent
        float memory_used_gb
        float memory_total_gb
        float disk_percent
        float disk_used_gb
        float disk_free_gb
        int uptime_seconds
        datetime recorded_at
    }
    ALERTS {
        int id PK
        string source_type
        string severity
        string category
        string title
        text message
        string error_code
        bool is_resolved
        datetime created_at
    }
    LOG_ANALYSES {
        int id PK
        string filename
        string source_origin
        int total_lines
        int info_count
        int warning_count
        int error_count
        int critical_count
        text summary
        datetime analyzed_at
    }
    LOG_ENTRIES {
        int id PK
        int analysis_id FK
        int line_number
        string entry_timestamp
        string component
        string severity
        text message
    }
    BACKGROUND_JOB_HISTORY {
        int id PK
        string job_id
        string job_name
        string start_time
        string end_time
        string duration
        string status
        string initiator
        string wp_id
        text error_details
        bool is_simulated
        datetime recorded_at
    }
    AUTOMATION_HISTORY {
        int id PK
        string script_id
        string script_name
        string source_type
        string status
        float duration_seconds
        text output
        text error_message
        datetime executed_at
    }
    APPLICATION_SETTINGS {
        int id PK
        string host_label
        int polling_interval_seconds
        int cpu_warn_threshold
        int ram_warn_threshold
        int disk_warn_threshold
        string default_sap_scenario
        datetime updated_at
    }
```

---

## 2. Table Specifications

### 2.1 `system_metrics` (`SystemMetrics`)
Stores **REAL WINDOWS DATA** snapshots collected via `psutil` so charts on Overview and Infrastructure Monitoring display genuine local history (`1H`, `6H`, `24H`).

| Column | SQLAlchemy Type | Constraints / Index | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, AUTOINCREMENT` | Unique metric row ID |
| `hostname` | `String(128)` | `NOT NULL` | Real Windows hostname (`socket.gethostname()`) |
| `cpu_percent` | `Float` | `NOT NULL` | Live CPU utilization % |
| `memory_percent` | `Float` | `NOT NULL` | Live RAM utilization % |
| `memory_used_gb` | `Float` | `NOT NULL` | Used physical RAM in GB |
| `memory_total_gb` | `Float` | `NOT NULL` | Total physical RAM in GB |
| `disk_percent` | `Float` | `NOT NULL` | Primary system volume utilization % |
| `disk_used_gb` | `Float` | `NOT NULL` | Primary disk used GB |
| `disk_free_gb` | `Float` | `NOT NULL` | Primary disk free GB |
| `uptime_seconds` | `Integer` | `NOT NULL` | Windows host uptime in seconds |
| `recorded_at` | `DateTime(timezone=True)` | `NOT NULL, INDEX, DEFAULT utcnow` | UTC capture timestamp |

---

### 2.2 `alerts` (`Alerts`)
Stores prioritized infrastructure alerts (from real Windows threshold checks) and persisted alert events.

| Column | SQLAlchemy Type | Constraints / Index | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, AUTOINCREMENT` | Alert ID |
| `source_type` | `String(32)` | `NOT NULL, INDEX` | `"REAL_WINDOWS_DATA"` or `"SIMULATED_DATA"` |
| `severity` | `String(16)` | `NOT NULL, INDEX` | `"CRITICAL"`, `"ERROR"`, `"WARNING"`, `"INFO"` |
| `category` | `String(64)` | `NOT NULL` | e.g., `"CPU"`, `"MEMORY"`, `"DISK"`, `"SAP_RFC"`, `"SAP_DUMP"` |
| `title` | `String(200)` | `NOT NULL` | Concise alert title |
| `message` | `Text` | `NOT NULL` | Diagnostic description |
| `error_code` | `String(100)` | `NULLABLE` | Optional signature for one-click AI Troubleshooting jump |
| `is_resolved` | `Boolean` | `NOT NULL, DEFAULT False` | Resolution flag |
| `created_at` | `DateTime(timezone=True)` | `NOT NULL, INDEX, DEFAULT utcnow` | Alert creation timestamp |

---

### 2.3 `log_analyses` (`LogAnalysis`)
Stores metadata and severity counts for every parsed SAP log file or sample preset.

| Column | SQLAlchemy Type | Constraints / Index | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, AUTOINCREMENT` | Analysis ID |
| `filename` | `String(255)` | `NOT NULL` | Original sanitized filename or preset name |
| `source_origin` | `String(32)` | `NOT NULL` | `"upload"`, `"preset"`, or `"raw"` |
| `total_lines` | `Integer` | `NOT NULL, DEFAULT 0` | Total lines processed |
| `info_count` | `Integer` | `NOT NULL, DEFAULT 0` | Count of `INFO` entries |
| `warning_count` | `Integer` | `NOT NULL, DEFAULT 0` | Count of `WARNING` entries |
| `error_count` | `Integer` | `NOT NULL, DEFAULT 0` | Count of `ERROR` entries |
| `critical_count` | `Integer` | `NOT NULL, DEFAULT 0` | Count of `CRITICAL` entries |
| `summary` | `Text` | `NOT NULL` | Human-readable error summary |
| `analyzed_at` | `DateTime(timezone=True)` | `NOT NULL, INDEX, DEFAULT utcnow` | Analysis completion timestamp |

**Relationship:** `entries = relationship("LogEntries", back_populates="analysis", cascade="all, delete-orphan")`

---

### 2.4 `log_entries` (`LogEntries`)
Stores parsed log rows linked to a parent `LogAnalysis` record.

| Column | SQLAlchemy Type | Constraints / Index | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, AUTOINCREMENT` | Entry ID |
| `analysis_id` | `Integer` | `ForeignKey("log_analyses.id", ondelete="CASCADE"), INDEX` | Parent analysis ID |
| `line_number` | `Integer` | `NOT NULL` | Source line number |
| `entry_timestamp` | `String(64)` | `NULLABLE` | Parsed timestamp string from log |
| `component` | `String(64)` | `NOT NULL, DEFAULT "SYSTEM"` | SAP component/trace tag (`ABAP/MEM`, `DB/HANA`, `R49`, etc.) |
| `severity` | `String(16)` | `NOT NULL, INDEX` | `"INFO"`, `"WARNING"`, `"ERROR"`, or `"CRITICAL"` |
| `message` | `Text` | `NOT NULL` | Parsed log message line |

**Relationship:** `analysis = relationship("LogAnalysis", back_populates="entries")`

---

### 2.5 `background_job_history` (`BackgroundJobHistory`)
Persists simulated SAP `SM37` job execution history (and allows future real SAP job imports via `is_simulated = False`).

| Column | SQLAlchemy Type | Constraints / Index | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, AUTOINCREMENT` | Row ID |
| `job_id` | `String(32)` | `NOT NULL, INDEX` | SAP job ID (e.g., `14213011`) |
| `job_name` | `String(128)` | `NOT NULL, INDEX` | Job name (e.g., `Z_BW_DELTA_EXTRACTION_FI`) |
| `start_time` | `String(64)` | `NOT NULL` | Job start timestamp |
| `end_time` | `String(64)` | `NULLABLE` | Job end timestamp (`"—"` if running) |
| `duration` | `String(32)` | `NOT NULL` | Formatted duration |
| `status` | `String(32)` | `NOT NULL, INDEX` | `"Running"`, `"Successful"`, `"Failed"` |
| `initiator` | `String(64)` | `NOT NULL` | Initiating user (`BATCH_SCHED`, `DDIC`, `ALEREMOTE`) |
| `wp_id` | `String(32)` | `NULLABLE` | Work process label (`BTC-06`) |
| `error_details` | `Text` | `NULLABLE` | Error message for failed jobs |
| `is_simulated` | `Boolean` | `NOT NULL, DEFAULT True` | Explicit simulation flag |
| `recorded_at` | `DateTime(timezone=True)` | `NOT NULL, DEFAULT utcnow` | Record creation timestamp |

---

### 2.6 `automation_history` (`AutomationHistory`)
Persists execution audit trail and captured console output for allowlisted Automation Center runs.

| Column | SQLAlchemy Type | Constraints / Index | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, AUTOINCREMENT` | Execution record ID |
| `script_id` | `String(32)` | `NOT NULL, INDEX` | Allowlisted script ID (`SCR-01`..`SCR-04`) |
| `script_name` | `String(200)` | `NOT NULL` | Script title |
| `source_type` | `String(32)` | `NOT NULL` | `"REAL_WINDOWS_DATA"` or `"SIMULATED_DATA"` |
| `status` | `String(32)` | `NOT NULL` | `"Success"`, `"Warning"`, `"Failed"` |
| `duration_seconds` | `Float` | `NOT NULL` | Execution time in seconds |
| `output` | `Text` | `NOT NULL` | Structured execution output |
| `error_message` | `Text` | `NULLABLE` | Error details if execution failed |
| `executed_at` | `DateTime(timezone=True)` | `NOT NULL, INDEX, DEFAULT utcnow` | Execution timestamp |

---

### 2.7 `application_settings` (`ApplicationSettings`)
Singleton configuration row (`id = 1`) storing non-secret UI and monitoring preferences.

| Column | SQLAlchemy Type | Constraints / Default | Description |
| :--- | :--- | :--- | :--- |
| `id` | `Integer` | `PRIMARY KEY, DEFAULT 1` | Singleton row ID |
| `host_label` | `String(128)` | `NOT NULL, DEFAULT "Local Windows 11 Host"` | Display label for host |
| `polling_interval_seconds` | `Integer` | `NOT NULL, DEFAULT 10` | Allowed values: `5`, `10`, `30` |
| `cpu_warn_threshold` | `Integer` | `NOT NULL, DEFAULT 75` | Range `50–95` (%) |
| `ram_warn_threshold` | `Integer` | `NOT NULL, DEFAULT 80` | Range `50–95` (%) |
| `disk_warn_threshold` | `Integer` | `NOT NULL, DEFAULT 85` | Range `50–95` (%) |
| `default_sap_scenario` | `String(64)` | `NOT NULL, DEFAULT "normal"` | Default simulator profile |
| `updated_at` | `DateTime(timezone=True)` | `NOT NULL, DEFAULT utcnow` | Last settings update timestamp |

> **Security Rule:** Passwords, SAP credentials, and `OPENAI_API_KEY` are **strictly prohibited** from `application_settings` and from all SQLite tables.

---

## 3. Connection & Lifecycle Rules
* SQLite engine configured with `connect_args={"check_same_thread": False}` for FastAPI thread safety and `PRAGMA foreign_keys=ON` enabled on every connection so cascading deletes (`LogAnalysis` → `LogEntries`) work reliably.
* `init_db()` creates all tables idempotently on FastAPI startup and seeds the default `ApplicationSettings` row (`id=1`) plus initial simulated `BackgroundJobHistory` entries if empty.
* `get_db()` provides a request-scoped `Session` with automatic rollback on exception and guaranteed `.close()` in `finally`.
