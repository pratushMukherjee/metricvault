# MetricVault

## Build & Run
./mvnw spring-boot:run

## Test
./mvnw test

## Architecture
- controller/ — REST endpoints (TransactionController, StatisticsController)
- service/ — Business logic (sliding window stats via StatisticsService, transaction lifecycle via TransactionService)
- model/ — JPA entities and DTOs (Java records: TransactionRequest, StatisticsResponse)
- repository/ — Data access (Spring Data JPA)
- exception/ — Error handling (GlobalExceptionHandler, InvalidTransactionException)
- config/ — Application configuration (Jackson ObjectMapper)

## Key Decisions
- BigDecimal for all money (never double/float) — avoids floating-point precision loss
- O(1) sliding window using circular buffer of 60 one-second buckets with AtomicReferenceArray
- Functional Java patterns (records, streams, Optional, sealed interfaces) paralleling Scala idioms
- H2 embedded database for portability — no external dependencies
- Immutable Bucket records with CAS (compare-and-swap) for lock-free thread safety
