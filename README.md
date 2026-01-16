# Usage Metering & Billing Backend (Java + Kafka)

[![Java](https://img.shields.io/badge/Java-21-blue)]()
[![Spring Boot](https://img.shields.io/badge/SpringBoot-3.2-green)]()
[![Kafka](https://img.shields.io/badge/Kafka-event--driven-orange)]()

> Event-driven usage metering and billing system demonstrating production-grade distributed systems, idempotency, event-time aggregation, reprocessing, and versioned pricing rules.

---

## Table of Contents

1. Problem Statement
2. System Overview
3. Architecture & ADRs
4. Event & Pricing Schemas
5. Getting Started / Demo
6. Security & Auth
7. API (Swagger)
8. How to Use (End-to-End)
9. Key Features
10. Advanced Features
11. Observability & Metrics
12. Future Enhancements
13. References

---

## Problem Statement

Modern SaaS platforms often charge customers based on **usage** (API calls, storage, compute). Correct billing is **complex**:

* Events can arrive late or out-of-order
* Duplicate events can occur
* Pricing rules can change over time
* Historical corrections may be needed

This system demonstrates **how to design a production-ready billing backend** in Java, leveraging Kafka for event-driven architecture.

---

## System Overview

**Core services:**

| Service                 | Responsibility                                                        |
| ----------------------- | --------------------------------------------------------------------- |
| **Usage Ingestion**     | REST API → validates events → publishes to Kafka                      |
| **Metering Service**    | Consumes events → idempotent aggregation → stores in Postgres         |
| **Invoice Service**     | Reads aggregates → applies pricing rules → generates invoice previews |
| **Reprocessing Worker** | Replays historical events for backfills or corrections                |

---

## Current Implementation (WIP)

* `common`: shared models for usage events, pricing rules, aggregates, and invoice previews
* `usage-ingestion-service` (port **8080**): `POST /usage-events` validates payloads and publishes to Kafka topic `usage-events` (outbox pattern, idempotent producer)
* `metering-service` (port **8081**): Kafka consumer aggregates usage, persists to Postgres with dedupe and late-event handling; exposes `GET /aggregates/{customerId}`
* `invoice-service` (port **8082**): pulls aggregates from metering, applies versioned pricing rules stored in Postgres, exposes `GET /invoice-preview`
* Observability: actuator endpoints (`/actuator/health`, `/actuator/prometheus`) and configurable counters for ingested/consumed/processed/duplicate/late events and invoice previews

The vertical slice persists aggregates and processed event IDs to Postgres for idempotency; pricing is externalized via configuration (with per-customer overrides).

---

## Architecture & ADRs

Design decisions documented in **Architecture Decision Records (ADRs)**:

| ADR     | Title                                               |
| ------- | --------------------------------------------------- |
| ADR-001 | Event-Driven Ingestion & Processing                 |
| ADR-002 | Idempotency Strategy                                |
| ADR-003 | Event-Time vs Processing-Time & Late Event Handling |
| ADR-004 | Reprocessing and Backfill Strategy                  |
| ADR-005 | Pricing Rules & Versioning                          |

> Each ADR explains **why** decisions were made, alternatives considered, and trade-offs.

---

## Event & Pricing Schemas

### Usage Event

```json
{
  "eventId": "uuid",
  "customerId": "cust_123",
  "metric": "api_calls",
  "quantity": 1,
  "eventTime": "2026-01-07T10:15:30Z",
  "receivedAt": "2026-01-07T10:15:32Z",
  "source": "api-gateway",
  "schemaVersion": 1
}
```

### Pricing Rule

```json
{
  "pricingVersion": "pricing_v1",
  "metric": "api_calls",
  "pricePerUnit": 0.0001,
  "currency": "EUR",
  "effectiveFrom": "2026-01-01"
}
```

> Schemas are versioned to support backfills, late events, and pricing changes.

---

## Getting Started / Demo

### Local Setup (current slice)

Prereqs: Java 21, Maven, Docker.

Start everything (Kafka in KRaft, Postgres, Prometheus, Grafana, all apps):

```bash
docker compose up -d
```

Services bind to `localhost`:

* Ingestion: **8080**
* Metering: **8081**
* Invoice: **8082**
* Grafana: **3000** (default admin/admin)
* Prometheus: **9090**

If you prefer running from source:

```bash
mvn -pl usage-ingestion-service spring-boot:run

mvn -pl metering-service spring-boot:run \
  -Dspring.kafka.bootstrap-servers=localhost:9092 \
  -DMETERING_DB_URL=jdbc:postgresql://localhost:5432/metering \
  -DMETERING_DB_USERNAME=billing \
  -DMETERING_DB_PASSWORD=billing

mvn -pl invoice-service spring-boot:run \
  -DMETERING_BASE_URL=http://localhost:8081 \
  -DINVOICE_DB_URL=jdbc:postgresql://localhost:5432/invoice \
  -DINVOICE_DB_USERNAME=billing \
  -DINVOICE_DB_PASSWORD=billing
```

### Security & Auth

* External APIs (ingestion, invoice): Basic Auth. Configure via env:
  * `SECURITY_BASIC_USER` / `SECURITY_BASIC_PASSWORD` (defaults: `admin`/`admin`).
* Internal calls (invoice -> metering): header `X-Internal-Token`, configured via `INTERNAL_API_TOKEN` (default: `internal-secret`).
* Health and Swagger endpoints are open.

Note: This security mechanism is too simplistic for production use. It's only intended for demo purposes. Any security mechanism to be used in production should rely on securing the services for any external requests of the public APIs and also for internal use between microservices. Any keys or credentials should be stored in a secrets manager. If user/role based access control is required, an extra user management service might be required with potential OAuth2 integration.

### API (Swagger)

* Ingestion: `http://localhost:8080/swagger-ui/index.html`
* Metering: `http://localhost:8081/swagger-ui/index.html`
* Invoice: `http://localhost:8082/swagger-ui/index.html`

Use basic auth in the browser when prompted.

### How to Use (End-to-End)

1) **Ingest a usage event**
```bash
curl -u admin:admin -X POST http://localhost:8080/usage-events \
  -H "Content-Type: application/json" \
  -d '{
        "eventId":"evt-123",
        "customerId":"cust-001",
        "metric":"api_calls",
        "quantity":1,
        "eventTime":"2026-01-16T10:00:00Z",
        "ingestedAt":"2026-01-16T10:00:01Z",
        "source":"api-gateway",
        "version":1
      }'
```

2) **Query aggregates (metering)**
```bash
curl -u admin:admin \
  -H "X-Internal-Token: internal-secret" \
  "http://localhost:8081/aggregates/cust-001?from=2026-01-16&to=2026-01-16"
```

3) **Preview invoice**
```bash
curl -u admin:admin \
  "http://localhost:8082/invoice-preview?customerId=cust-001&startDate=2026-01-16&endDate=2026-01-16"
```

4) **Check metrics**
```bash
curl http://localhost:8080/actuator/prometheus
```

### Running tests

```bash
mvn -pl usage-ingestion-service,metering-service,invoice-service -am test
```

Metering integration tests use Testcontainers for Kafka/Postgres; enable the `testcontainers` profile or set `-DenableTestcontainers=true`.

Ingestion outbox JPA integration tests run on in-memory H2 (PostgreSQL mode) with a mocked KafkaTemplate and validate duplicate handling plus metrics (`usage.events.outbox.pending`, `usage.events.duplicate`).

### Demo script

After `docker compose up -d` brings up the stack, you can seed events and run an invoice preview via:

```bash
./scripts/demo.sh
```

The script sends current, duplicate, late, and invalid events, waits a few seconds, then requests an invoice preview. It prints helpful URLs for Swagger, Grafana, and Prometheus as you go. Ensure Docker services are already running before executing it.

---

## Key Features

* Event-driven ingestion via Kafka
* Idempotent aggregation (prevents double-counting)
* Event-time vs processing-time aggregation
* Late-event handling with configurable windows
* Versioned pricing rules & immutable invoices
* Reprocessing / backfill capabilities

---

## Advanced Features (High-Signal)

* Metrics and observability for late and duplicate events
* Exactly-once processing semantics with Kafka transactions
* Multi-customer and multi-plan simulation
* Optional CLI for batch reprocessing

---

## Observability & Metrics

* Prometheus / Grafana dashboards (or logs)
* Metrics include:

    * Events processed
    * Duplicates skipped
    * Late events handled
    * Reprocessing runs

---

## Future Enhancements

* Pricing experiments / dynamic pricing per customer
* Event schema evolution support
* PDF generation or integration with SaaS billing UI
* Kafka Streams or ksqlDB for real-time aggregation
