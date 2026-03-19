# MetricVault — Project Plan

## Goals

Build a real-time transaction statistics aggregation engine inspired by Stripe's statistics
aggregation service. The system must:

1. Accept financial transactions via REST API
2. Compute aggregate statistics (count, sum, avg, min, max) over a 60-second sliding window
3. Return statistics in O(1) time complexity
4. Handle concurrent access safely
5. Demonstrate functional Java patterns that parallel Scala idioms

## Architecture Decisions

### BigDecimal for Money
All monetary values use `BigDecimal` — never `double` or `float`. This prevents the classic
floating-point precision problem (e.g., `0.1 + 0.2 != 0.3` in IEEE 754). Money values are
serialized as JSON strings to preserve precision across the wire.

### O(1) Sliding Window via Circular Buffer
Rather than scanning all transactions on each statistics query (O(n)), we maintain a circular
buffer of 60 one-second buckets. Each bucket stores pre-aggregated count, sum, min, and max.
Querying statistics iterates exactly 60 buckets regardless of transaction volume.

### Sealed Interfaces for Result Types
Transaction creation returns a sealed interface (`CreateResult`) with two variants: `Created`
and `Expired`. This mirrors Scala's sealed traits / ADTs and enables exhaustive pattern matching.

### Lock-Free Concurrency
Buckets are immutable records stored in an `AtomicReferenceArray`. Updates use compare-and-swap
(CAS) loops, avoiding lock contention under high throughput. This mirrors functional concurrency
patterns common in Scala/Akka.

## Sliding Window Algorithm

```
Time:    [  0  |  1  |  2  | ... | 58 | 59 ]   <- 60 one-second buckets
Index:   [  0  |  1  |  2  | ... | 58 | 59 ]   <- epochSecond % 60

On transaction at time T:
  index = T.epochSecond % 60
  if bucket[index].epochSecond == T.epochSecond:
      bucket[index] = bucket[index].merge(amount)    // same second, accumulate
  else:
      bucket[index] = Bucket.init(T.epochSecond, amount)  // stale, reset

On GET /statistics:
  now = currentEpochSecond
  windowStart = now - 59
  for each bucket:
      if bucket.epochSecond >= windowStart:
          aggregate into result
  return result
```

## Testing Strategy

- **Unit tests (StatisticsServiceTest)**: Sliding window correctness, expired bucket handling,
  BigDecimal precision, concurrent access safety, reset behavior.
- **Unit tests (TransactionServiceTest)**: Validation rules (future timestamps, expired timestamps),
  creation flow, Optional-based retrieval.
- **Integration tests (TransactionControllerTest)**: Full HTTP request/response cycle via MockMvc,
  status codes (201, 204, 404, 422), JSON structure.
- **Integration tests (StatisticsControllerTest)**: Statistics endpoint responses, empty state.
- **Context test (MetricVaultApplicationTests)**: Spring Boot context loads without errors.

Total: 18 tests covering all critical paths.
