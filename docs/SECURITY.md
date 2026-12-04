# Security & Reliability Guide

## 1. Secrets & Environment Variables
* `.env`, `backend/.env`, and `frontend/.env` are excluded from version control via `.gitignore`.
* `.env.example` files contain safe placeholder defaults only (`OPENAI_API_KEY=` left blank).
* `OPENAI_API_KEY` is read strictly on the backend from `backend/.env` via `pydantic-settings`. It is **never** stored in SQLite (`application_settings`), **never** returned by `GET /api/settings`, and **never** bundled into the React frontend.

## 2. Safe Automation Execution
* `POST /api/automation/execute` accepts only a `script_id` validated against `SCRIPT_REGISTRY` (`SCR-01`, `SCR-02`, `SCR-03`, `SCR-04`).
* Arbitrary shell commands, `eval()`, `exec()`, and `subprocess(..., shell=True)` are strictly prohibited.
* Any runtime exception inside an automation handler is caught safely, logged as `status="Failed"` in `automation_history`, and returned cleanly without leaking stack traces.

## 3. File Upload Validation (`SAP Log Analyzer`)
* **Allowed extensions:** `.log`, `.txt`, `.csv` only (HTTP `415` otherwise).
* **Size cap:** Maximum `5 MB` (`MAX_LOG_UPLOAD_BYTES`) per upload (HTTP `413` if exceeded).
* **Filename sanitization:** Path traversal components (`../`) and unsafe characters are stripped via `sanitize_filename()`.
* **Content safety:** Rejects empty files and binary `\x00` payloads (HTTP `400`), parses text in memory without writing unnecessary raw files to disk, and **never executes** commands or strings found inside uploaded logs.

## 4. AI Advisory Guardrail
* All AI / rule-based outputs carry `verification_required: true` and an explicit disclaimer: recommendations never execute automatically against Windows or SAP.

## 5. Error Handling & Database Safety
* Global exception handlers in `backend/app/core/exceptions.py` return uniform JSON error envelopes without exposing internal stack traces or secrets.
* SQLite enforces `PRAGMA foreign_keys=ON` and `CheckConstraint` bounds (`50–95%`) on alert thresholds.
