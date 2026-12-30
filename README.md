# Product Search Greenfield

A local product catalog search application built with Spring Boot, MongoDB and React. Viewers can search active products by literal name prefix, filter by category and browse paginated results.

## Screenshot

![Product search results in the browser](docs/screenshots/product-search.png)

## Features

- Case-insensitive literal prefix search and category filtering
- Stable, server-side pagination with exact result counts
- MongoDB compound indexes for search and sorting
- Responsive React interface with debounced search, loading, empty and error states
- Local JWT-protected search endpoint and deterministic synthetic seed data

Login, administration and deployment are outside the scope of this exercise.

## Prerequisites

- JDK 21 or newer
- Node.js 20.19+ (20.x) or 22.12+ with npm
- MongoDB 7, installed locally or started with Docker Compose
- Python 3.10 or newer for the local token and benchmark scripts

The Maven Wrapper downloads Maven on first use.

## Local setup

Run the following commands from the repository root in PowerShell.

### 1. Start MongoDB

If MongoDB is already running on `127.0.0.1:27017`, use that instance. Otherwise, with Docker available, run

```powershell
docker compose up -d mongo
```

The Compose port is bound to localhost. The backend defaults to `mongodb://127.0.0.1:27017/catalog`. Set `MONGODB_URI` to use another local database.

### 2. Configure local access

Create a Python environment and generate a temporary signing key and viewer token.

```powershell
python -m venv .venv
.\.venv\Scripts\python.exe -m pip install "PyJWT>=2.10,<3" "pymongo>=4.10,<5"

$bytes = New-Object byte[] 32
$rng = [System.Security.Cryptography.RandomNumberGenerator]::Create()
$rng.GetBytes($bytes)
$rng.Dispose()
$env:JWT_SECRET = [Convert]::ToBase64String($bytes)
$env:DEV_VIEWER_TOKEN = & .\.venv\Scripts\python.exe scripts/local-token.py
```

The token lasts 30 minutes. Keep the key and token out of Git and logs. Open a second PowerShell window from this configured shell so it inherits the environment.

```powershell
Start-Process powershell.exe -ArgumentList '-NoExit' -WorkingDirectory (Get-Location).Path
```

### 3. Start the backend

In the original PowerShell window, run

```powershell
.\backend\mvnw.cmd -f backend/pom.xml spring-boot:run "-Dspring-boot.run.profiles=local"
```

The local profile seeds 50,007 synthetic products into an empty collection. Existing products are never deleted. If the collection is incomplete, select a fresh local database. Search becomes available after startup completes.

### 4. Start the frontend

In the second PowerShell window, run

```powershell
Set-Location frontend
npm.cmd ci
npm.cmd run dev
```

Open [http://localhost:5173/](http://localhost:5173/). The local Vite proxy attaches the viewer token to search requests. The browser receives no signing key or token.

When the token expires, stop Vite with `Ctrl+C`. From the repository root in that same configured shell, issue a new token using the same key and restart Vite.

```powershell
Set-Location ..
$env:DEV_VIEWER_TOKEN = & .\.venv\Scripts\python.exe scripts/local-token.py
Set-Location frontend
npm.cmd run dev
```

## Search API

The endpoint is `GET /api/v1/products/search` and requires a viewer or admin bearer token.

```powershell
Invoke-RestMethod -Headers @{ Authorization = "Bearer $env:DEV_VIEWER_TOKEN" } `
  -Uri "http://127.0.0.1:8080/api/v1/products/search?q=alpha&category=TOOLS&page=0&size=2"
```

| Parameter | Default | Rules |
|---|---|---|
| `q` | Empty | Literal prefix, up to 80 trimmed characters |
| `category` | All | `TOOLS`, `OFFICE` or `ELECTRONICS` |
| `page` | `0` | Zero-based, from 0 to 1000 |
| `size` | `20` | From 1 to 100 |

Responses include `items`, `page`, `size`, `total` and `totalPages`. Invalid input returns 400, missing or invalid tokens return 401, and insufficient roles return 403.

## Tests

With MongoDB running on the default local port, run the backend tests from the repository root.

```powershell
.\backend\mvnw.cmd -f backend/pom.xml test
```

The integration tests use uniquely named temporary databases and remove their own test data.

With the backend running and the viewer token in the environment, run the frontend checks from a configured terminal.

```powershell
Set-Location frontend
npm.cmd ci
npx.cmd playwright install chromium
npm.cmd run build
npm.cmd run lint
npm.cmd run test:e2e
```

Playwright starts Vite on port 5173. Stop any separately running Vite instance before running the browser tests.

## Performance

With the seeded backend running and the viewer token set, run from the repository root.

```powershell
.\.venv\Scripts\python.exe scripts/benchmark.py --runs 60 --warmup 5
.\.venv\Scripts\python.exe scripts/benchmark.py --explain
```

## Design and verification

- [Design decisions](docs/decisions.md)
- [Performance evidence](docs/performance.md)
- [Development verification](docs/verification.md)
