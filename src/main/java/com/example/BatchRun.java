package com.example;

import java.time.Instant;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Represents a thread-safe batch upload run for price records.
 * <p>
 * Maintains an internal state machine (STARTED, COMPLETED, CANCELLED) and enforces valid transitions.
 * Only the latest PriceRecord per id (by asOf) is kept. On completion, a snapshot of staged records is returned.
 * All operations are thread-safe using a ReentrantLock.
 */
public class BatchRun {
    /**
     * Batch state enum. Only allows valid transitions: STARTED → COMPLETED or CANCELLED.
     */
    private enum State { STARTED, COMPLETED, CANCELLED }

    private final ReentrantLock lock = new ReentrantLock();
    private State state = State.STARTED;
    // Map from instrument id to latest PriceRecord (by asOf)
    private final Map<String, PriceRecord> staged = new HashMap<>();

    /**
     * Uploads a list of PriceRecord objects to this batch.
     * If multiple records have the same id, only the one with the latest asOf is kept.
     *
     * @param records list of PriceRecord objects (must not be null or contain nulls)
     * @throws IllegalStateException if batch is not in STARTED state
     * @throws NullPointerException if records or any record is null
     */
    public void upload(List<PriceRecord> records) {
        Objects.requireNonNull(records, "records must not be null");
        lock.lock();
        try {
            ensureState(State.STARTED);
            for (PriceRecord rec : records) {
                Objects.requireNonNull(rec, "record must not be null");
                staged.merge(rec.getId(), rec, (oldRec, newRec) ->
                        newRec.getAsOf().isAfter(oldRec.getAsOf()) ? newRec : oldRec);
            }
        } finally {
            lock.unlock();
        }
    }

    /**
     * Completes the batch, making it immutable and returning a snapshot of staged records.
     *
     * @return an immutable map of instrument id to PriceRecord
     * @throws IllegalStateException if batch is not in STARTED state
     */
    public Map<String, PriceRecord> complete() {
        lock.lock();
        try {
            ensureState(State.STARTED);
            state = State.COMPLETED;
            // Return an immutable snapshot
            return Collections.unmodifiableMap(new HashMap<>(staged));
        } finally {
            lock.unlock();
        }
    }

    /**
     * Cancels the batch, discarding all staged data.
     *
     * @throws IllegalStateException if batch is not in STARTED state
     */
    public void cancel() {
        lock.lock();
        try {
            ensureState(State.STARTED);
            state = State.CANCELLED;
            staged.clear();
        } finally {
            lock.unlock();
        }
    }

    /**
     * Ensures the batch is in the expected state, else throws IllegalStateException.
     */
    private void ensureState(State expected) {
        if (state != expected) {
            throw new IllegalStateException("Batch is in state " + state + ", expected " + expected);
        }
    }

    /**
     * Returns the current state (for testing or monitoring).
     */
    public String getState() {
        lock.lock();
        try {
            return state.name();
        } finally {
            lock.unlock();
        }
    }
}
