# PocketPilot AI — Optional Server Deployment Guide

The PocketPilot AI client works **100% offline** without any backend. Deploy `:server` only when optional cross-device sync or server-proxied AI explanations are desired.

## Prerequisites
- Docker & Docker Compose (or JDK 17 + PostgreSQL 16).
- Copy `server/.env.example` to `.env` (never commit `.env`) and set strong `DATABASE_PASSWORD` and 32+ character `JWT_SECRET`.

## Local Docker Startup
```bash
cd server
docker compose up --build
```
The server runs `V1__initial_schema.sql` automatically on startup and exposes `/health` and `/ready` on port `8080`.

## Production Hardening
- Terminate **HTTPS/TLS** at a reverse proxy (Caddy, Nginx, or Cloud Load Balancer) in front of port `8080`.
- Store `JWT_SECRET`, `DATABASE_PASSWORD`, and `AI_PROVIDER_API_KEY` in your cloud secrets manager.
- Schedule regular `pg_dump` backups of PostgreSQL and verify restore drills.
