# ADR-006: Observability & Outbox Hardening (2026-01-16)

## Status
Accepted

## Context
We added several capabilities after the initial ADRs:

- Micrometer + OpenTelemetry OTLP export (opt-in) across services.
- Prometheus scraping and Grafana dashboards for ingestion/metering/invoice KPIs including duplicate and late-event counts.
- Outbox duplicate handling in ingestion needed to avoid transaction rollbacks and to surface metrics reliably.
- Integration testing for the ingestion outbox needed to run without external infrastructure.

## Decision
- All services expose `/actuator/prometheus` and tag metrics with `application`.
- OTLP tracing/export is supported via Micrometer + OTEL; it is disabled by default and enabled via environment (`OTEL_EXPORTER_OTLP_ENABLED`, endpoint).
- Ingestion outbox now pre-checks duplicates via repository `existsByEventId` before persisting, increments `usage.events.duplicate`, and avoids rollback noise from unique constraints.
- Added JPA integration tests for the outbox using H2 in PostgreSQL mode plus a mocked KafkaTemplate, asserting persisted rows and counters (`usage.events.outbox.pending`, `usage.events.duplicate`).

## Consequences
- Prometheus/Grafana immediately see ingestion metrics (including duplicates/late) without hitting secured endpoints.
- Duplicate ingestion requests return 202 and are counted without failing the transaction.
- Contributors can run the outbox integration tests locally without Postgres/Kafka, increasing coverage and stability.
- OTEL can be turned on in docker-compose via `OTEL_EXPORTER_OTLP_ENABLED=true` and the collector endpoint; remains safe/off by default for local runs.
