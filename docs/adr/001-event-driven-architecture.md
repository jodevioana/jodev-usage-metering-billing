# ADR-001: Event-Driven Ingestion & Processing


## Context

The system needs to handle usage events from external clients and internal services, aggregate them per customer and metric, and generate invoices. Requirements include:

* High reliability: no lost events, accurate billing
* Idempotency: prevent double-counting of duplicate events
* Scalability: support increasing number of events per second
* Reprocessing: ability to replay historical events to correct aggregates

Two main approaches were considered for ingestion and processing:

1. **Synchronous REST API → Direct DB writes**
2. **REST API → Event Bus → Asynchronous Consumers**

---

## Decision

**Chosen approach:** **REST API → Event Bus → Asynchronous Consumers**

* External clients submit events via REST API
* Ingestion Service validates and publishes events to Kafka (or SNS/SQS)
* Metering Service consumes events asynchronously, aggregates usage, and persists to PostgreSQL
* Billing Service periodically reads aggregates to generate invoices
* Reprocessing Worker can replay historical events from the event bus

---

## Rationale

1. **Decoupling and Scalability**

    * Direct DB writes would tightly couple ingestion and processing, creating bottlenecks
    * Event bus allows multiple consumers and asynchronous processing

2. **Reliability**

    * Event bus retains messages for reprocessing, ensuring no data loss
    * Supports retries and late-event handling

3. **Idempotency**

    * Consumers can enforce idempotent processing with unique event IDs and Redis
    * Avoids double-counting if events are submitted multiple times

4. **Reprocessing**

    * Historical events can be replayed to fix errors or recalculate invoices
    * Essential for correctness-critical billing systems

5. **Observability**

    * Asynchronous pipeline allows better metrics, tracing, and alerting
    * Each service can independently instrument metrics and logs

---

## Alternatives Considered

### Alternative 1: Direct REST → DB Writes

* Pros: Simpler, fewer components
* Cons: Blocks clients if DB is slow, no buffering, harder to scale, no reprocessing

### Alternative 2: Direct Kafka Ingestion from Clients

* Pros: True event-driven ingestion, very scalable
* Cons: External clients rarely integrate with Kafka directly; adds security and operational complexity

---

## Consequences

**Positive**

* Production-ready architecture demonstrating real-world distributed systems practices
* High-signal portfolio project for senior-level roles
* Supports late events, retries, and backfills

**Negative / Trade-offs**

* Slightly more complex than a simple REST → DB approach
* Requires Kafka or SQS setup (can be done via Docker Compose for local dev)
* Clients need REST integration layer

---

## References

* Martin Kleppmann, *Designing Data-Intensive Applications*
* AWS Event-Driven Architectures: [https://aws.amazon.com/event-driven-architecture/](https://aws.amazon.com/event-driven-architecture/)

---