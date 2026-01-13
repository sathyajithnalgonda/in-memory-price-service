package com.example;

import java.time.Instant;
import java.util.Objects;

/**
 * Immutable record representing a price entry.
 * <p>
 * This class is immutable because all fields are final, there are no setters, and the constructor enforces non-null values.
 * Once created, the state of a PriceRecord cannot be changed, ensuring thread-safety and predictability.
 */
public final class PriceRecord {
    private final String id;
    private final Instant asOf;
    private final Object payload;

    /**
     * Constructs an immutable PriceRecord.
     *
     * @param id      the unique identifier (must not be null)
     * @param asOf    the timestamp of the record (must not be null)
     * @param payload the associated payload (must not be null)
     * @throws NullPointerException if any argument is null
     */
    public PriceRecord(String id, Instant asOf, Object payload) {
        this.id = Objects.requireNonNull(id, "id must not be null");
        this.asOf = Objects.requireNonNull(asOf, "asOf must not be null");
        this.payload = Objects.requireNonNull(payload, "payload must not be null");
    }

    public String getId() {
        return id;
    }

    public Instant getAsOf() {
        return asOf;
    }

    public Object getPayload() {
        return payload;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        PriceRecord that = (PriceRecord) o;
        return id.equals(that.id) && asOf.equals(that.asOf) && payload.equals(that.payload);
    }

    @Override
    public int hashCode() {
        return Objects.hash(id, asOf, payload);
    }
}
