# ADR-002: Idempotency Strategy

## Context

In a usage metering system, duplicate events can occur due to client retries, network issues, or system failures. Correct billing depends on ensuring each event is counted exactly once.

Requirements:

* Prevent duplicate aggregation of the same usage event
* Support reprocessing and backfills without creating double-counts
* Scale to high event throughput

---

## Decision

**Chosen strategy:** **Event ID + Redis deduplication + Idempotent database writes**

* Each event carries a globally unique `eventId`
* Metering Service checks Redis cache for `eventId` before processing
* If not present, process event and store `eventId` in Redis with TTL matching retention period
* Database writes are idempotent (upserts or incremental counters) to handle rare race conditions
* Reprocessing Worker uses the same mechanism to prevent double-counting

---

## Rationale

1. **Event ID**

    * Ensures global uniqueness and simplifies deduplication logic

2. **Redis Deduplication**

    * Fast, in-memory check for recently processed events
    * TTL prevents unbounded growth

3. **Idempotent Database Writes**

    * Handles rare race conditions or Kafka redelivery
    * Guarantees aggregates remain correct even with retries

4. **Supports Reprocessing**

    * Same deduplication logic applies when replaying historical events

---

## Alternatives Considered

### Alternative 1: Only Database-Based Deduplication

* Pros: Fewer components
* Cons: Slower, potential DB contention at high throughput

### Alternative 2: Client-Enforced Idempotency Only

* Pros: Simple pipeline
* Cons: Cannot trust clients completely; server must still enforce correctness

---

## Consequences

**Positive**

* Ensures correctness-critical billing system remains accurate
* Demonstrates production-ready event processing practices
* Handles duplicates, retries, and reprocessing

**Negative / Trade-offs**

* Adds Redis dependency
* Slightly more complex than naïve aggregation
* TTL management required to balance memory usage vs deduplication window

---

## References

* Martin Kleppmann, *Designing Data-Intensive Applications*
* Kafka exactly-once semantics and idempotent producers
