# ADR-003: Event-Time vs Processing-Time & Late Event Handling

## Context

Usage events may arrive late due to:
- Network delays
- Client retries
- Temporary outages
- Offline or batch-reporting clients

Since the system generates **usage-based invoices**, correctness depends on billing customers for *when the usage actually occurred*, not when it was processed.

Requirements:
- Correct aggregation per billing period
- Support for late-arriving events
- Predictable and explainable billing behavior
- Bounded complexity and resource usage

---

## Decision

**Chosen strategy:** **Event-Time Aggregation with an Allowed Lateness Window**

- Each usage event includes an `eventTime` timestamp representing when the usage occurred
- Aggregation is based on `eventTime`, not processing time
- A configurable *lateness window* (e.g. 24 hours) is defined
- Events arriving within the lateness window update existing aggregates
- Events arriving outside the lateness window are:
    - Logged and counted separately, or
    - Handled via a reprocessing/backfill workflow

Billing is always based on event-time aggregates.

---

## Rationale

1. **Billing Accuracy**
    - Customers expect to be billed for actual usage time
    - Processing-time aggregation can misattribute usage to the wrong billing period

2. **Resilience to Delays**
    - Network or client issues should not result in incorrect invoices
    - Late events are common in real-world systems

3. **Bounded Complexity**
    - A lateness window avoids unbounded state growth
    - Prevents continuous mutation of historical billing periods

4. **Operational Transparency**
    - Late events can be monitored and alerted
    - Clear explanation for how corrections are handled

---

## Alternatives Considered

### Alternative 1: Processing-Time Aggregation Only
- **Pros:** Simple implementation
- **Cons:** Incorrect billing when events arrive late; unacceptable for billing systems

### Alternative 2: Unlimited Event-Time Updates
- **Pros:** Maximum accuracy
- **Cons:** Unbounded state, constant recomputation, operational complexity

---

## Consequences

### Positive
- Accurate billing aligned with customer expectations
- Robust handling of delayed or retried events
- Demonstrates production-grade, correctness-focused design

### Negative / Trade-offs
- More complex aggregation logic
- Requires storage design that supports event-time windows
- Late events beyond the window require separate handling

---

## References
- Martin Kleppmann, *Designing Data-Intensive Applications*
- Apache Kafka: Event-Time vs Processing-Time
- Google Dataflow / Apache Beam: Windowing and Late Data
