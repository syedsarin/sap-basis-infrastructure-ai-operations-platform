# Technical Architecture

## 1. Layered System Design

```text
React 19 + Vite + Tailwind CSS v4 + Recharts (Port 5173)
  │  src/api/client.js & platformApi.js (HTTP/JSON over CORS)
  ▼
FastAPI + Pydantic v2 + Uvicorn (Port 8000)
  ├── app/api/          (9 modular REST routers + Swagger /docs)
  ├── app/core/         (config.py, database.py, db_init.py, exceptions.py, security.py)
  ├── app/schemas/      (Request/response validation schemas)
  ├── app/services/
  │     ├── windows_monitor.py    --> Live psutil Windows 11 collection
  │     ├── sap_provider.py       --> Abstract SapProvider contract
  │     ├── log_analyzer.py       --> .log/.txt/.csv parser & pattern detector
  │     ├── ai_troubleshooter.py  --> Rule-based Basis KB + optional OpenAI API
  │     ├── automation_service.py --> Strict allowlist (SCR-01..SCR-04)
  │     ├── reports_service.py    --> Consolidated SQLite reports & CSV/JSON export
  │     └── db_repository.py      --> SQLAlchemy 2.0 CRUD layer
  └── app/simulator/
        ├── scenarios.py          --> 5 consistent S4H scenarios
        └── sap_simulator.py      --> SimulatedSapProvider(SapProvider)
  │
  ▼  SQLAlchemy 2.0 ORM (WAL + Foreign Keys ON)
SQLite Database (<project-root>\backend\data\sap_ops.db)
```

---

## 2. Key Architectural Decisions

1. **Strict Real vs. Simulated Separation:** `windows_monitor.py` never imports from `app/simulator/`. Real Windows metrics are persisted to `system_metrics` and tagged `REAL_WINDOWS_DATA`; SAP simulator responses are tagged `SIMULATED_DATA`.
2. **Future-Ready SAP Provider Interface:** `SapProvider` (`app/services/sap_provider.py`) decouples API routes from data sources. Replacing `SimulatedSapProvider` with a future authorized connector (`SAPControl`, `PyRFC`, or `SAP Gateway OData`) requires only implementing `SapProvider` and wiring credentials/SDKs—no frontend rewrite needed.
3. **Lightweight Local Persistence:** SQLite runs in-process with zero external DB server overhead (ideal for 8 GB RAM). Additive schema changes are applied idempotently on startup via `apply_lightweight_migrations()`.
4. **Resilient AI Troubleshooting:** `ai_troubleshooter.py` checks `settings.OPENAI_API_KEY` from `backend/.env`. If absent or unreachable, it transparently falls back to a 9-signature deterministic SAP Basis knowledge base.
5. **Standardized Error Handling:** `exceptions.py` catches `AppError`, `HTTPException`, `RequestValidationError` (`422`), and unhandled `500` errors into a single predictable JSON envelope.
