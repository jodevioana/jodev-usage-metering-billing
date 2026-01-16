# ADR-004: Reprocessing and Backfill Strategy

## Context

In a usage metering and billing system, historical data may need to be recomputed due to:
- Late-arriving events outside the allowed lateness window
- Bugs in aggregation or pricing logic
- Changes in pricing rules
- Operational incidents or partial outages

Because billing is correctness-critical, the system must support **safe and repeatable reprocessing** of historical data.

---

## Decision

**Chosen strategy:** **Event Replay with Idempotent Aggregation**

- Usage events are retained in the event bus for a defined retention period
- A dedicated **Reprocessing Worker** can replay events from a given time range
- Reprocessing uses the same metering logic as live processing
- Idempotency guarantees prevent double-counting
- Billing artifacts (aggregates and invoices) can be recomputed deterministically

Reprocessing is an explicit, controlled operation—not automatic.

---

## Rationale

1. **Correctness over Convenience**
    - Billing errors must be correctable
    - Manual data fixes are error-prone and non-auditable

2. **Code Reuse**
    - Reprocessing uses the same aggregation logic as live processing
    - Reduces risk of divergence between live and backfill paths

3. **Safety**
    - Idempotent processing ensures replayed events do not inflate usage
    - Controlled execution avoids accidental large-scale recomputation

4. **Operational Realism**
    - Most real billing systems require backfills at some point
    - Explicit tooling is preferable to ad-hoc scripts

---

## Alternatives Considered

### Alternative 1: No Reprocessing Support
- **Pros:** Simpler system
- **Cons:** Billing errors become permanent or require manual fixes

### Alternative 2: Direct Database Corrections
- **Pros:** Fast to apply
- **Cons:** Hard to audit, easy to introduce inconsistencies, not repeatable

---

## Consequences

### Positive
- Enables correction of historical billing data
- Supports late events and pricing changes
- Demonstrates mature, production-oriented system design

### Negative / Trade-offs
- Requires event retention and replay tooling
- Increases operational complexity
- Reprocessing can be resource-intensive if not scoped carefully

---

## References
- Martin Kleppmann, *Designing Data-Intensive Applications*
- Kafka log retention and replay patterns
- Stripe & SaaS billing backfill practices
