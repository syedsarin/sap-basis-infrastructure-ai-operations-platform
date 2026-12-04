PRAGMA foreign_keys = ON;
PRAGMA journal_mode = WAL;

CREATE TABLE IF NOT EXISTS alerts (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    source_type VARCHAR(32) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    category VARCHAR(64) NOT NULL,
    title VARCHAR(200) NOT NULL,
    message TEXT NOT NULL,
    error_code VARCHAR(100),
    is_resolved BOOLEAN NOT NULL,
    created_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS application_settings (
    id INTEGER NOT NULL PRIMARY KEY,
    host_label VARCHAR(128) NOT NULL,
    polling_interval_seconds INTEGER NOT NULL,
    cpu_warn_threshold INTEGER NOT NULL,
    ram_warn_threshold INTEGER NOT NULL,
    disk_warn_threshold INTEGER NOT NULL,
    default_sap_scenario VARCHAR(64) NOT NULL,
    updated_at DATETIME NOT NULL,
    CONSTRAINT ck_cpu_thresh CHECK (cpu_warn_threshold >= 50 AND cpu_warn_threshold <= 95),
    CONSTRAINT ck_ram_thresh CHECK (ram_warn_threshold >= 50 AND ram_warn_threshold <= 95),
    CONSTRAINT ck_disk_thresh CHECK (disk_warn_threshold >= 50 AND disk_warn_threshold <= 95)
);

CREATE TABLE IF NOT EXISTS automation_history (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    script_id VARCHAR(32) NOT NULL,
    script_name VARCHAR(200) NOT NULL,
    source_type VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    duration_seconds FLOAT NOT NULL,
    output TEXT NOT NULL,
    error_message TEXT,
    executed_at DATETIME NOT NULL
);

CREATE TABLE IF NOT EXISTS background_job_history (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    job_id VARCHAR(32) NOT NULL,
    job_name VARCHAR(128) NOT NULL,
    start_time VARCHAR(64) NOT NULL,
    end_time VARCHAR(64),
    duration VARCHAR(32) NOT NULL,
    status VARCHAR(32) NOT NULL,
    initiator VARCHAR(64) NOT NULL,
    wp_id VARCHAR(32),
    error_details TEXT,
    is_simulated BOOLEAN NOT NULL,
    recorded_at DATETIME NOT NULL,
    start_condition VARCHAR(64) NOT NULL DEFAULT 'Immediate',
    scheduled_start VARCHAR(64)
);

CREATE TABLE IF NOT EXISTS log_analyses (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    filename VARCHAR(255) NOT NULL,
    source_origin VARCHAR(32) NOT NULL,
    total_lines INTEGER NOT NULL,
    info_count INTEGER NOT NULL,
    warning_count INTEGER NOT NULL,
    error_count INTEGER NOT NULL,
    critical_count INTEGER NOT NULL,
    summary TEXT NOT NULL,
    analyzed_at DATETIME NOT NULL,
    log_category VARCHAR(64) NOT NULL DEFAULT 'SAP_TRACE',
    provenance VARCHAR(32) NOT NULL DEFAULT 'SIMULATED_DATA',
    ai_source VARCHAR(32) NOT NULL DEFAULT 'rule_based',
    detected_issues_json TEXT,
    root_cause_suggestions_json TEXT,
    recommended_actions_json TEXT
);

CREATE TABLE IF NOT EXISTS log_entries (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    analysis_id INTEGER NOT NULL,
    line_number INTEGER NOT NULL,
    entry_timestamp VARCHAR(64),
    component VARCHAR(64) NOT NULL,
    severity VARCHAR(16) NOT NULL,
    message TEXT NOT NULL,
    error_code VARCHAR(64),
    pattern_category VARCHAR(64),
    FOREIGN KEY(analysis_id) REFERENCES log_analyses (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS system_metrics (
    id INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
    hostname VARCHAR(128) NOT NULL,
    cpu_percent FLOAT NOT NULL,
    memory_percent FLOAT NOT NULL,
    memory_used_gb FLOAT NOT NULL,
    memory_total_gb FLOAT NOT NULL,
    disk_percent FLOAT NOT NULL,
    disk_used_gb FLOAT NOT NULL,
    disk_free_gb FLOAT NOT NULL,
    uptime_seconds INTEGER NOT NULL,
    recorded_at DATETIME NOT NULL
);

CREATE INDEX IF NOT EXISTS ix_alerts_created_at ON alerts (created_at);
CREATE INDEX IF NOT EXISTS ix_alerts_severity ON alerts (severity);
CREATE INDEX IF NOT EXISTS ix_alerts_source_type ON alerts (source_type);
CREATE INDEX IF NOT EXISTS ix_automation_history_executed_at ON automation_history (executed_at);
CREATE INDEX IF NOT EXISTS ix_automation_history_script_id ON automation_history (script_id);
CREATE INDEX IF NOT EXISTS ix_background_job_history_job_id ON background_job_history (job_id);
CREATE INDEX IF NOT EXISTS ix_background_job_history_job_name ON background_job_history (job_name);
CREATE INDEX IF NOT EXISTS ix_background_job_history_status ON background_job_history (status);
CREATE INDEX IF NOT EXISTS ix_log_analyses_analyzed_at ON log_analyses (analyzed_at);
CREATE INDEX IF NOT EXISTS ix_log_entries_analysis_id ON log_entries (analysis_id);
CREATE INDEX IF NOT EXISTS ix_log_entries_severity ON log_entries (severity);
CREATE INDEX IF NOT EXISTS ix_system_metrics_recorded_at ON system_metrics (recorded_at);
