#!/bin/sh
set -e

# ── Vercel Container Runtime entrypoint ─────────────────────────
# Do NOT wait for PostgreSQL here. Vercel's startup timeout (~28s)
# is far shorter than the 60s DB wait used by docker-compose.
# Start Spring Boot immediately; HikariCP retries DB connections
# in the background while the HTTP server is already accepting traffic.

exec java \
  -XX:+UseContainerSupport \
  -XX:MaxRAMPercentage=75.0 \
  -jar /app/app.jar
