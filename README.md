# SAP Basis Infrastructure & AI Operations Platform

A complete, lightweight, local full-stack web application for **Windows 11 infrastructure monitoring**, **isolated SAP S/4HANA Basis simulation**, **SAP log parsing & analysis**, **AI-assisted Basis troubleshooting (with rule-based fallback)**, **allowlisted automation**, and **consolidated CSV/JSON reporting**.

> **Important Data Provenance Notice:**
> - Windows CPU, RAM, Disk, Uptime, Processes, and Services are **REAL WINDOWS DATA** collected live from your local Windows 11 PC via OSHI (`6.6.5`).
> - All SAP S/4HANA `S4H` landscape metrics (`SM50`, `SM37`, `SM59`, HANA DB, and built-in sample logs) are **SIMULATED DATA** via `SimulatedSapProvider`—there is **no live SAP server connection**.
> - AI / rule-based troubleshooting guidance is **AI ADVISORY** and requires human verification before making changes.

---

## Final Architecture & Technology Stack

* **Frontend:** React 19, Vite 6, Tailwind CSS v4, React Router (`react-router-dom`), Recharts, Lucide React (`frontend/`)
* **Backend:** Java 17 LTS, Spring Boot `3.3.6`, Maven Wrapper `3.3.2` (`mvnw.cmd` / Maven `3.9.9`), Spring Web, Actuator, Validation (`backend-java/`)
* **Database:** SQLite 3 (`backend-java/data/sap_ops.db`) via Spring Data JPA, `sqlite-jdbc`, and Hibernate `SQLiteDialect` (`ddl-auto=none`, WAL mode, foreign keys enabled)
* **Windows Monitoring:** OSHI (`com.github.oshi:oshi-core:6.6.5`) collecting real Windows CPU, memory, disk, process, and service metrics
* **SAP Environment Simulator:** Isolated `SapProvider` (`SimulatedSapProvider`) providing 5 deterministic SAP `S4H` scenarios (not connected to any live SAP host)
* **AI Troubleshooting:** 9-signature rule-based SAP Basis knowledge base with optional OpenAI integration via `OPENAI_API_KEY`
* **Testing:** JUnit 5 + Mockito + Spring Boot Test (`30` automated tests), `vite build`

---

## Project Structure

```text
<project-root>\
├── frontend/                   # React + Vite + Tailwind CSS v4 app
│   ├── src/
│   │   ├── api/                # Backend HTTP client & typed endpoints
│   │   ├── components/         # Reusable layout shell, badges, Recharts, modals
│   │   ├── data/               # Navigation metadata & fallback preview constants
│   │   ├── pages/              # All 11 application pages
│   │   └── utils/              # Client CSV/JSON helpers
│   ├── vite.config.js          # Dev server (5173) & /api proxy to localhost:8000
│   └── package.json
├── backend-java/               # Java 17 + Spring Boot 3.3.6 backend
│   ├── .mvn/                   # Maven Wrapper 3.3.2 (Maven 3.9.9) & 8 GB RAM JVM heap config
│   ├── data/                   # Local SQLite database directory (sap_ops.db gitignored)
│   ├── mvnw.cmd                # Windows wrapper (handles unset JAVA_HOME & '&' in path)
│   ├── pom.xml                 # Spring Boot Web, Actuator, Validation, JPA, OSHI, Commons CSV
│   └── src/
│       ├── main/java/com/sapbasis/ops/
│       │   ├── config/         # AppProperties, CorsConfig, OshiConfig
│       │   ├── controller/     # 8 @RestController classes (31 /api/* routes + root)
│       │   ├── domain/         # 7 JPA entities & SqliteTimestampConverter
│       │   ├── dto/            # Mixed snake_case/camelCase API contracts
│       │   ├── exception/      # AppException & GlobalExceptionHandler (422/404/413/415)
│       │   ├── repository/     # 7 Spring Data JPA repositories
│       │   ├── security/       # UploadValidator & ScriptAllowlistValidator
│       │   ├── service/        # Health, WindowsMonitor, SapProvider, Log, AI, Automation, Reports, Settings
│       │   └── simulator/      # SapScenarioCatalog & SimulatedSapProvider (SIMULATED_DATA)
│       ├── main/resources/
│       │   ├── application.properties
│       │   └── sample_logs/    # 6 built-in simulated SAP trace/log presets (.log, .txt, .csv)
│       └── test/               # 30 JUnit 5, Mockito & Spring Boot integration tests
├── mockup/                     # Original Gemini TSX wireframe (preserved untouched)
├── docs/                       # Installation, architecture, API, database, security & audit guides
├── SPRING_BOOT_MIGRATION_PLAN.md
├── PYTHON_REMOVAL_AUDIT.md
└── README.md
```

---

## Quick Start (Windows 11 PowerShell)

### 1. Start the Java Spring Boot Backend (Terminal 1 — Port 8000)

```powershell
cd "<project-root>\backend-java"
.\mvnw.cmd spring-boot:run
```

> JVM memory limits (`-Xms128m -Xmx384m`) are preconfigured in `backend-java\.mvn\jvm.config` and `pom.xml` for 8 GB RAM machines, and `.\mvnw.cmd` handles spaces/`&` in `<project-root>` without requiring a global Maven install. Snapshot persistence defaults to `app.monitoring.persist-snapshots=true` (override with `$env:INFRA_PERSIST_SNAPSHOTS="false"`). Optional OpenAI diagnostics can be enabled via `$env:OPENAI_API_KEY`.

* API Root: `http://localhost:8000/`
* Health Check: `http://localhost:8000/api/health`
* Spring Actuator Health: `http://localhost:8000/actuator/health`

### 2. Start the React Frontend (Terminal 2 — Port 5173)

```powershell
cd "<project-root>\frontend"
npm run dev
```

* Web App: `http://localhost:5173/` (uses `VITE_API_BASE_URL=http://localhost:8000` from `frontend\.env` or Vite's `/api` dev proxy)

### 3. Build & Run Automated Tests

```powershell
# Java Spring Boot unit + integration suite (30 tests) & executable JAR packaging
cd "<project-root>\backend-java"
.\mvnw.cmd clean test
.\mvnw.cmd clean package

# Frontend production build
cd "<project-root>\frontend"
npm run build
```

---

## Documentation Index

* [Installation Guide](docs/INSTALLATION.md)
* [Spring Boot Migration Plan](SPRING_BOOT_MIGRATION_PLAN.md)
* [Python Removal Audit](PYTHON_REMOVAL_AUDIT.md)
* [User Guide (All 11 Pages)](docs/USER_GUIDE.md)
* [Technical Architecture](docs/TECHNICAL_ARCHITECTURE.md)
* [API Reference](docs/API_REFERENCE.md)
* [Database Guide](docs/DATABASE_GUIDE.md)
* [Testing Guide](docs/TESTING.md)
* [Security Guide](docs/SECURITY.md)
* [Data Provenance Guide](docs/DATA_PROVENANCE.md)
* [Known Limitations & Future SAP Integration](docs/LIMITATIONS.md)
