# PolyglotMesh

A browser-based multi-language code execution platform powered by **GraalVM 24.1.2**, **Spring Boot 3.4.5 WebFlux**, **Reactive MongoDB**, and **React + Monaco Editor**.

---

## Architecture

```
React (Vite + Monaco Editor + Recharts)
           │  Axios /api/
           ▼
Spring Boot WebFlux (port 8080)
  ├── ExecutionController  POST /api/execution/run, /stop, /interop
  ├── ScriptController     GET/POST/PUT/DELETE /api/scripts
  ├── MetricsController    GET /api/metrics
  ├── BenchmarkController  POST /api/benchmark
  └── ExecutionService
       ├── PythonLanguageExecutor  → GraalPy 24.1.2 (sandboxed Context)
       ├── JavaScriptLanguageExecutor → GraalJS 24.1.2 (sandboxed Context)
       └── JavaLanguageExecutor   → JDK 21 child process (javac + -Xmx128m)
           MongoDB (Reactive)
```

---

## Prerequisites

- **Docker Desktop** running (Linux containers)
- Ports **8080** and **3000** available

---

## Quickstart with Docker

```bash
# 1. Copy environment template
cp .env.example .env

# 2. Build and start all services
docker compose up --build

# 3. Open the browser IDE
http://localhost:3000
```

The build downloads GraalVM 24.1.2 language runtimes from Maven Central automatically.

---

## Local Development (without Docker)

### Backend

Requires **GraalVM JDK 21** or **OpenJDK 21** on PATH.

```bash
cd polyglotmesh-backend
./mvnw spring-boot:run
```

Backend listens on `http://localhost:8080`.

### Frontend

Requires **Node.js 20+**.

```bash
cd polyglotmesh-frontend
npm install
npm start
```

Frontend listens on `http://localhost:3000` and proxies `/api` to `localhost:8080`.

---

## REST API

### Execute Code
```
POST /api/execution/run
{
  "language": "python",         // python | js | java
  "code": "print(10 + 20)",
  "requestId": "optional-uuid",
  "isolationMode": "graal_context"  // graal_context | os_process
}
```

### Cancel Execution
```
POST /api/execution/stop
{ "requestId": "uuid-from-run" }
```

### Polyglot Interop Demo (Java HashMap shared into Python then JS)
```
POST /api/execution/interop
{ "price": 1000, "discount": 10 }
```

### Scripts CRUD
```
GET    /api/scripts
POST   /api/scripts
GET    /api/scripts/{id}
PUT    /api/scripts/{id}
DELETE /api/scripts/{id}
```

### Metrics
```
GET /api/metrics?historyLimit=20
```

### Benchmark
```
POST /api/benchmark
{ "language": "python", "iterations": 10 }
```

---

## Security Design

| Control | Mechanism |
|---|---|
| Filesystem access | `IOAccess.NONE` on every GraalVM Context |
| Network access | `IOAccess.NONE` + `allowCreateProcess(false)` |
| Environment variables | `EnvironmentAccess.NONE` |
| Java class lookup | `allowHostClassLookup(className -> false)` |
| Thread/process spawn | `allowCreateThread(false)`, `allowCreateProcess(false)` |
| Statement limit | `ResourceLimits.statementLimit(500_000)` |
| Execution timeout | Watchdog thread calls `Context.close(true)` after 5s |
| Output bomb | `BoundedOutputStream` caps stdout + stderr at 128 KB |
| Code size | Request validated to max 64 KB |
| Java isolation | Child JVM `-Xmx128m`, cleared environment, temp directory |
| Container isolation | Optional: `CONTAINER_ISOLATION_ENABLED=true` launches Docker containers with `--network=none --cap-drop=ALL --pids-limit=64` |
| Worker pool | `ThreadPoolExecutor` with bounded queue prevents unbounded resource use |
| Event loop | All execution offloaded via `Schedulers.boundedElastic()` |

---

## Acceptance Criteria

- [x] Open browser IDE and write Python / JS code
- [x] Execute code and receive actual GraalVM output
- [x] Syntax and runtime errors displayed with line numbers
- [x] Java HashMap passed to Python and JS without JSON serialization
- [x] Dangerous operations restricted by GraalVM sandbox
- [x] Long-running executions terminated via POST /api/execution/stop
- [x] Scripts saved and loaded from MongoDB
- [x] Execution metrics reflect real JVM measurements
- [x] Application deployed via `docker compose up --build`
