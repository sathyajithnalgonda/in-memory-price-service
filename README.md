# In-Memory Last Value Price Service

## Problem Summary
This service provides a thread-safe, in-memory solution for managing and querying the latest price per instrument, supporting atomic batch uploads. It is designed for scenarios where producers upload prices in batches and consumers require consistent, up-to-date last values without seeing partial or in-progress data.

## Design Overview
- **Core API:** The `LastPriceService` interface defines batch lifecycle methods and last price queries.
- **Implementation:** `InMemoryLastPriceService` uses a `ConcurrentHashMap` and atomic reference swapping to ensure thread-safety and atomic visibility of completed batches.
- **Batch Handling:** Each batch is managed by a `BatchRun` instance, which enforces state transitions and deduplication by instrument id and asOf timestamp.

## Batch Lifecycle
1. **Start:** Producer calls `startBatch()` to obtain a batch ID.
2. **Upload:** Producer uploads one or more chunks (max 1000 records per chunk) using `uploadChunk()`. Only the latest asOf per instrument id is staged.
3. **Complete:** On `completeBatch()`, all staged prices become atomically visible to consumers.
4. **Cancel:** On `cancelBatch()`, all staged data is discarded and never visible.

Consumers never see partial or in-progress batches; only fully completed batches are visible.

## Thread-Safety and Consistency Guarantees
- All public methods are thread-safe.
- No global locks; per-batch and per-instrument concurrency is used.
- Batch completion is atomic: consumers see either the old or new state, never a mix.
- Cancelled or incomplete batches have no effect on visible data.
- Defensive handling of invalid batch IDs and chunk size violations.

## Performance Characteristics
- Reads are lock-free and scale linearly with the number of instruments.
- Batch completion uses atomic reference swapping for O(1) visibility update.
- No blocking on global locks; contention is minimized to per-batch operations.
- Suitable for high-frequency, low-latency environments where persistence is not required.

## Possible Future Improvements
- Add persistence (e.g., disk or database) for durability.
- Support for batch metadata and audit logging.
- Instrument-level versioning or history queries.
- Configurable retention and memory management.
- Metrics and monitoring for operational visibility.
- Pluggable validation and enrichment hooks for incoming price records.
