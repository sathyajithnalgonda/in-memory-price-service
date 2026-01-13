package com.example;

import java.time.Instant;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicReference;

/**
 * In-memory, thread-safe implementation of LastPriceService.
 * <p>
 * Uses per-batch and per-instrument concurrency to avoid global locks.
 * Consumers never see partial batches: batch completion is atomically visible via an AtomicReference swap.
 * Cancelled batches are discarded. Max chunk size is enforced per upload.
 */
public class InMemoryLastPriceService implements LastPriceService {
    // Holds the last completed prices, atomically swapped on batch completion
    private final AtomicReference<Map<String, PriceRecord>> lastPrices = new AtomicReference<>(new ConcurrentHashMap<>());
    // Active batches: batchId -> BatchRun
    private final ConcurrentHashMap<String, BatchRun> batches = new ConcurrentHashMap<>();
    // Max chunk size per upload
    private static final int MAX_CHUNK_SIZE = 1000;

    /**
     * Starts a new batch and returns its unique ID.
     */
    @Override
    public String startBatch() {
        String batchId = UUID.randomUUID().toString();
        batches.put(batchId, new BatchRun());
        return batchId;
    }

    /**
     * Uploads a chunk of price records to the specified batch.
     * Enforces max chunk size and batch validity.
     */
    @Override
    public void uploadChunk(String batchId, List<PriceRecord> records) {
        if (records == null || records.size() > MAX_CHUNK_SIZE) {
            throw new IllegalArgumentException("Chunk size must be 1-" + MAX_CHUNK_SIZE);
        }
        BatchRun batch = batches.get(batchId);
        if (batch == null) {
            throw new IllegalArgumentException("Invalid or unknown batchId: " + batchId);
        }
        batch.upload(records);
    }

    /**
     * Completes the batch and atomically updates the visible last prices.
     * Only one batch can update the visible map at a time, but no global lock is held.
     */
    @Override
    public void completeBatch(String batchId) {
        BatchRun batch = batches.remove(batchId);
        if (batch == null) {
            throw new IllegalArgumentException("Invalid or unknown batchId: " + batchId);
        }
        Map<String, PriceRecord> batchSnapshot = batch.complete();
        // Atomically merge batchSnapshot into lastPrices
        lastPrices.getAndUpdate(current -> {
            // Copy to avoid mutating the shared map
            Map<String, PriceRecord> updated = new ConcurrentHashMap<>(current);
            for (Map.Entry<String, PriceRecord> entry : batchSnapshot.entrySet()) {
                String id = entry.getKey();
                PriceRecord newRec = entry.getValue();
                updated.merge(id, newRec, (oldRec, rec) ->
                        rec.getAsOf().isAfter(oldRec.getAsOf()) ? rec : oldRec);
            }
            return updated;
        });
    }

    /**
     * Cancels the batch and discards all staged data.
     */
    @Override
    public void cancelBatch(String batchId) {
        BatchRun batch = batches.remove(batchId);
        if (batch == null) {
            throw new IllegalArgumentException("Invalid or unknown batchId: " + batchId);
        }
        batch.cancel();
    }

    /**
     * Returns the last price for the given instrument id, or null if not found.
     * The returned map is never partially updated due to atomic swap on batch completion.
     */
    @Override
    public PriceRecord getLastPrice(String instrumentId) {
        if (instrumentId == null) return null;
        return lastPrices.get().get(instrumentId);
    }

    /**
     * Returns the asOf timestamp of the last price for the given instrument id, or null if not found.
     */
    @Override
    public Instant getLastPriceAsOf(String instrumentId) {
        PriceRecord rec = getLastPrice(instrumentId);
        return rec != null ? rec.getAsOf() : null;
    }
}
