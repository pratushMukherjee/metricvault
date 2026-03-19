# MetricVault

A real-time transaction statistics aggregation engine with O(1) sliding time windows. Built as a portfolio project inspired by Stripe's statistics aggregation infrastructure.

## Architecture

```mermaid
graph LR
    Client([Client]) --> TC[TransactionController]
    Client --> SC[StatisticsController]
    TC --> TS[TransactionService]
    SC --> SS[StatisticsService]
    TS --> SS
    TS --> TR[TransactionRepository]
    TR --> DB[(H2 Database)]
    SS --> CB[Circular Buffer<br/>60 one-second buckets]

    style CB fill:#f9f,stroke:#333
    style DB fill:#bbf,stroke:#333
```

## Sliding Window Algorithm

The statistics engine achieves O(1) query time using a circular buffer of 60 one-second buckets:

```
                        Sliding Window (60 seconds)
   ┌──────────────────────────────────────────────────────┐
   │                                                      │
   ▼                                                      │
 ┌────┬────┬────┬────┬─────────────────────┬────┬────┐   │
 │ B0 │ B1 │ B2 │ B3 │  ...  ...  ...  ... │B58 │B59 │   │
 └────┴────┴────┴────┴─────────────────────┴────┴────┘   │
   ▲                                                      │
   │    Each bucket stores: epochSecond, count,           │
   │    sum (BigDecimal), min, max                        │
   │                                                      │
   └── index = epochSecond % 60 ──────────────────────────┘

   • On INSERT: O(1) — update one bucket via CAS
   • On QUERY:  O(1) — scan 60 fixed-size buckets
   • Thread-safe via AtomicReferenceArray + immutable records
```

## Features

- **Transaction Ingestion** — Accept transactions via REST API with full validation
- **O(1) Real-Time Statistics** — Aggregate stats over a 60-second sliding window
- **BigDecimal Precision** — All monetary amounts use BigDecimal, never floating-point
- **Thread-Safe** — Lock-free concurrency via CAS operations on immutable records
- **Paginated History** — Browse past transactions with Spring Data pagination
- **Functional Java Patterns** — Records, sealed interfaces, streams, and Optional paralleling Scala idioms

### Functional Java Patterns (Scala-adjacent)

This project deliberately uses Java features that parallel Scala idioms, demonstrating familiarity with functional programming concepts:

| Java Feature | Scala Equivalent | Used In |
|---|---|---|
| `record` | `case class` | TransactionRequest, StatisticsResponse, Bucket |
| `sealed interface` | `sealed trait` | CreateResult (Created / Expired) |
| `Stream API` | Collection ops (`.map`, `.filter`) | GlobalExceptionHandler |
| `Optional<T>` | `Option[T]` | TransactionService.findById |
| Pattern matching (`instanceof`) | `match` expression | TransactionController |
| Immutable records + CAS | Akka-style concurrency | StatisticsService |

## Tech Stack

- **Java 17** — Records, sealed interfaces, pattern matching
- **Spring Boot 3.2.5** — REST, dependency injection, testing
- **H2 Database** — Embedded, zero-configuration persistence
- **JUnit 5 + Mockito** — Unit and integration testing
- **Maven** (via Maven Wrapper) — Build and dependency management

## Quick Start

### Prerequisites
- Java 17+ (`java -version`)
- No Maven installation needed (Maven Wrapper included)

### Run
```bash
# Clone and run
cd metricvault
./mvnw spring-boot:run
```

The server starts at http://localhost:8080.

### H2 Console
Access the database console at http://localhost:8080/h2-console with:
- JDBC URL: `jdbc:h2:mem:metricvault`
- Username: `sa`
- Password: (empty)

## API Documentation

### POST /api/v1/transactions
Create a new transaction.

```bash
curl -X POST http://localhost:8080/api/v1/transactions \
  -H "Content-Type: application/json" \
  -d '{
    "amount": 42.99,
    "merchant": "Stripe Press",
    "category": "Books",
    "timestamp": "'$(date -u +%Y-%m-%dT%H:%M:%SZ)'"
  }'
```

**Responses:**
| Status | Meaning |
|--------|---------|
| 201 | Transaction created successfully |
| 204 | Transaction older than 60 seconds (outside sliding window) |
| 422 | Validation error (future timestamp, missing fields, etc.) |

### GET /api/v1/statistics
Get real-time aggregate statistics for the last 60 seconds.

```bash
curl http://localhost:8080/api/v1/statistics
```

**Response:**
```json
{
  "count": 10,
  "sum": "1234.56",
  "avg": "123.46",
  "min": "10.00",
  "max": "500.00"
}
```

Note: All monetary values are strings (BigDecimal serialized) to prevent floating-point precision loss.

### GET /api/v1/transactions
List transactions (paginated).

```bash
curl "http://localhost:8080/api/v1/transactions?page=0&size=10"
```

### GET /api/v1/transactions/{id}
Get a single transaction by ID.

```bash
curl http://localhost:8080/api/v1/transactions/1
```

### DELETE /api/v1/transactions
Clear all transactions and reset statistics.

```bash
curl -X DELETE http://localhost:8080/api/v1/transactions
```

## Testing

```bash
# Run all tests
./mvnw test

# Run a specific test class
./mvnw test -Dtest=StatisticsServiceTest

# Run with verbose output
./mvnw test -Dsurefire.useFile=false
```

The test suite includes 18 tests:
- 8 StatisticsService tests (sliding window, concurrency, BigDecimal precision)
- 5 TransactionService tests (validation, creation, retrieval)
- 6 Controller integration tests (MockMvc, HTTP status codes)
- 1 Context load test

## Docker

```bash
# Build
docker build -t metricvault .

# Run
docker run -p 8080:8080 metricvault
```

The multi-stage Dockerfile produces a minimal JRE-based image (~150MB) running as a non-root user.
