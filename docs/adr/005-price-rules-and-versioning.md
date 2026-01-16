# ADR-005: Pricing Rules & Versioning

## Context

The billing system converts aggregated usage into monetary charges using pricing rules.
Over time, pricing rules may change due to:
- New pricing models
- Contract renegotiations
- Product evolution
- Bug fixes or corrections

Billing correctness and auditability require that historical invoices remain consistent with the pricing rules that were valid at the time they were generated.

---

## Decision

**Chosen strategy:** **Versioned Pricing Rules with Immutable Invoices**

- Pricing rules are explicitly versioned (e.g. `pricing_v1`, `pricing_v2`)
- Each invoice references the pricing version used to generate it
- Pricing rules are treated as immutable once published
- New pricing changes result in a new pricing version
- Reprocessing can optionally regenerate invoices using either:
    - The original pricing version (default)
    - A newer pricing version (explicit operation)

---

## Rationale

1. **Auditability**
    - Historical invoices must be explainable and reproducible
    - Versioning allows exact reconstruction of billing decisions

2. **Safety**
    - Prevents accidental modification of past invoices
    - Eliminates silent pricing changes

3. **Flexibility**
    - Supports future pricing experiments or migrations
    - Allows controlled recomputation when needed

4. **Operational Clarity**
    - Makes pricing changes explicit and traceable
    - Simplifies debugging billing discrepancies

---

## Pricing Rule Representation

Pricing rules are represented as structured, versioned configurations:

```json
{
  "version": "pricing_v2",
  "effectiveFrom": "2026-02-01",
  "rates": {
    "api_calls": {
      "unit": "request",
      "pricePerUnit": 0.0001
    },
    "storage_gb": {
      "unit": "GB",
      "pricePerUnit": 0.20
    }
  }
}
