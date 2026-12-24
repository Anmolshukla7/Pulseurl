# PulseURL — Distributed URL Shortener & Click Analytics Engine

A production-ready full-stack URL shortener and real-time analytics platform built with **Java 17**, **Spring Boot 3**, **Redis**, **Bucket4j**, **PostgreSQL**, **Docker**, and **React 18 + Tailwind CSS**.

## Key Architecture & Features

- **Base62 Collision-Free Short Codes:** Converts auto-generated relational database IDs into compact Base62 codes (`0-9`, `a-z`, `A-Z`), with support for custom aliases and configurable TTL expiration.
- **Redis Cache-Aside Lookup:** `GET /{shortCode}` checks Redis (`pulseurl:url:{code}`) before hitting SQL, serving redirects at low latency and automatically evicting expired or disabled links.
- **Distributed Rate Limiting (Bucket4j + Redis):** `RateLimitFilter` enforces token-bucket quotas per IP/user (`POST /api/urls` and `GET /{shortCode}`) using Lettuce CAS operations in Redis, returning `429 Too Many Requests` + `Retry-After` on abuse.
- **Asynchronous Click Analytics (`@Async`):** Click events (browser, OS, device type, referrer, UTC date) are recorded asynchronously so analytics persistence never slows down user redirects.
- **JWT Auth & Dashboard:** Users can register/login, search/manage their links, toggle active status, delete links, and explore Recharts daily click graphs and breakdowns.
- **Swagger / OpenAPI:** Interactive API documentation at `/swagger-ui.html`.

## Project Structure

```text
pulseurl/
├── backend/                 # Spring Boot 3 REST API, Redis Cache, Bucket4j, JPA, Tests, Dockerfile
├── frontend/                # React 18 + Vite + Tailwind + Recharts analytics dashboard
├── docker-compose.yml       # PostgreSQL 16 + Redis 7 + PulseURL Backend
├── render.yaml              # Render Docker Web Service Blueprint
└── .env.example             # Environment variable template
```

## Quick Start (Local Development — Zero External Setup)

### 1. Run Backend (`dev` profile with embedded H2 + in-memory cache/rate-limiter)
```powershell
cd backend
.\mvnw.cmd spring-boot:run
```
API runs at `http://localhost:8080` and Swagger UI at `http://localhost:8080/swagger-ui.html`.

### 2. Run Frontend
```powershell
cd frontend
npm install
npm run dev
```
UI runs at `http://localhost:5173`.

## Full Distributed Stack (Docker: PostgreSQL + Redis + Backend)
```powershell
docker compose up --build
```

## Running Tests
```powershell
cd backend
.\mvnw.cmd test -B
```

## Cloud Deployment (Free Stack)
- **Backend:** Render (`Docker`, root directory `backend`) with PostgreSQL (Aiven / Neon / Render) + **Upstash Redis** (`REDIS_ENABLED=true`, `REDIS_URL=rediss://...`).
- **Frontend:** Vercel (`frontend/`, set `VITE_API_BASE_URL` to your Render backend URL).
