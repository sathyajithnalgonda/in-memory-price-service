package com.example;

import java.time.Instant;
import java.util.List;

/**
 * Service interface for managing and querying last prices with batch upload support.
 * <p>
 * Producers upload prices in batches, each with a lifecycle: start, upload chunks, complete, or cancel.
 * Consumers can query the last price for an instrument by id, determined by the latest asOf timestamp.
 * Consumers never see partial batches; only fully completed batches are visible.
 */
public interface LastPriceService {

    /**
     * Starts a new batch upload session.
     *
     * @return a unique batch identifier
     */
    String startBatch();

    /**
     * Uploads a chunk of price records to the specified batch.
     *
     * @param batchId the batch identifier returned by {@link #startBatch()}
     * @param records the list of price records to upload (must not be null or contain nulls)
     * @throws IllegalArgumentException if batchId is invalid or batch is not active
     * @throws NullPointerException if records or any record is null
     */
    void uploadChunk(String batchId, List<PriceRecord> records);

    /**
     * Completes the specified batch, making all uploaded prices visible to consumers atomically.
     *
     * @param batchId the batch identifier
     * @throws IllegalArgumentException if batchId is invalid or batch is not active
     */
    void completeBatch(String batchId);

    /**
     * Cancels the specified batch, discarding all uploaded prices in that batch.
     *
     * @param batchId the batch identifier
     * @throws IllegalArgumentException if batchId is invalid or batch is not active
     */
    void cancelBatch(String batchId);

    /**
     * Retrieves the last price for the given instrument id, determined by the latest asOf timestamp among all completed batches.
     *
     * @param instrumentId the instrument identifier
     * @return the last PriceRecord for the instrument, or null if not found
     */
    PriceRecord getLastPrice(String instrumentId);

    /**
     * Retrieves the asOf timestamp of the last price for the given instrument id, or null if not found.
     *
     * @param instrumentId the instrument identifier
     * @return the asOf timestamp of the last price, or null if not found
     */
    Instant getLastPriceAsOf(String instrumentId);
}
