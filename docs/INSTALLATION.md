# Installation & Setup Guide (Windows 11)

This guide explains how to set up and run the **SAP Basis Infrastructure & AI Operations Platform** locally on Windows 11 with **Java 17 + Spring Boot 3.3.6** and **React + Vite**.

---

## 1. Prerequisites

* **Operating System:** Windows 11 (64-bit)
* **Java Development Kit:** Java `17` LTS (`17.0.9+` verified; global Maven is **not** required—use the bundled Maven Wrapper `.\mvnw.cmd`)
* **Node.js & npm:** Node `v22.18.0` and npm `10.9.3` (or newer LTS)
* **Git:** Git for Windows (`2.53+`)

---

## 2. Java 17 / Spring Boot Backend (`<project-root>\backend-java`)

The bundled Maven Wrapper (`.\mvnw.cmd`) automatically detects `java` on `PATH` if `JAVA_HOME` is unset, quotes spaces and `&` in `<project-root>`, and enforces lightweight JVM heap limits (`-Xms128m -Xmx384m` via `.mvn\jvm.config` and `pom.xml`) suited for 8 GB RAM machines.

1. Navigate to `backend-java\`:
   ```powershell
   cd "<project-root>\backend-java"
   ```

2. Verify the Maven Wrapper (`3.3.2` / Maven `3.9.9`) and Java `17`:
   ```powershell
   .\mvnw.cmd -version
   ```

3. Run the JUnit 5 + Mockito + Spring Boot test suite (`30` tests):
   ```powershell
   .\mvnw.cmd clean test
   ```

4. Package the executable Spring Boot JAR:
   ```powershell
   .\mvnw.cmd clean package
   ```

5. Optional environment variables (set in your PowerShell session before starting—never commit secrets):
   * `$env:SAP_OPS_DB_PATH` — override SQLite database location (defaults to `./data/sap_ops.db`)
   * `$env:INFRA_PERSIST_SNAPSHOTS` — defaults to `true`; set to `"false"` to disable DB metric snapshot writes
   * `$env:OPENAI_API_KEY` — optional OpenAI key for AI Troubleshooting (leave unset to use the built-in 9-case rule-based fallback)
   * `$env:OPENAI_MODEL` — defaults to `gpt-4o-mini`

---

## 3. Frontend Setup (`<project-root>\frontend`)

1. Navigate to `frontend\`:
   ```powershell
   cd "<project-root>\frontend"
   ```

2. Install Node packages into `frontend\node_modules` (using a temporary local cache on `D:`):
   ```powershell
   npm install --cache .\.npm-cache
   Remove-Item -Recurse -Force .\.npm-cache -ErrorAction SilentlyContinue
   ```

3. Create or verify `frontend\.env` from `frontend\.env.example`:
   ```powershell
   Copy-Item .env.example .env -Force
   ```
   Contents:
   ```env
   VITE_API_BASE_URL=http://localhost:8000
   ```
   *(You may also leave `VITE_API_BASE_URL=` empty to route `/api` calls through the Vite development proxy in `frontend\vite.config.js`.)*

> **Note about the `&` in the project folder name:** Because the folder name contains `&` (`SAP Basis Infrastructure & AI Operations Platform`), `frontend/package.json` invokes `node ./node_modules/vite/bin/vite.js` directly instead of `.bin\vite.cmd`, and `backend-java\mvnw.cmd` quotes directory variables so both tools run cleanly in Windows `cmd.exe` and PowerShell.

---

## 4. Running Both Servers Locally

Open **two** PowerShell windows:

**Terminal 1 — Java Spring Boot Backend (Port 8000):**
```powershell
cd "<project-root>\backend-java"
.\mvnw.cmd spring-boot:run
```
Or run the packaged JAR directly:
```powershell
cd "<project-root>\backend-java"
java -Xms128m -Xmx384m -jar target\sap-basis-ops-backend-1.0.0-SNAPSHOT.jar
```

**Terminal 2 — React + Vite Frontend (Port 5173):**
```powershell
cd "<project-root>\frontend"
npm run dev
```

Then open **http://localhost:5173/** in your browser and verify backend health at **http://localhost:8000/api/health** or **http://localhost:8000/actuator/health**.
