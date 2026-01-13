package com.example;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.function.Executable;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.assertj.core.api.Assertions.*;

class InMemoryLastPriceServiceTest {
    private InMemoryLastPriceService service;

    @BeforeEach
    void setUp() {
        service = new InMemoryLastPriceService();
    }

    @Test
    void pricesAreNotVisibleBeforeBatchCompletion() {
        String batchId = service.startBatch();
        PriceRecord rec = new PriceRecord("A", Instant.now(), "payload1");
        service.uploadChunk(batchId, List.of(rec));
        assertThat(service.getLastPrice("A")).isNull();
    }

    @Test
    void pricesBecomeVisibleAfterBatchCompletion() {
        String batchId = service.startBatch();
        PriceRecord rec = new PriceRecord("A", Instant.now(), "payload1");
        service.uploadChunk(batchId, List.of(rec));
        service.completeBatch(batchId);
        assertThat(service.getLastPrice("A")).isEqualTo(rec);
    }

    @Test
    void latestAsOfWinsForSameInstrumentId() {
        String batchId = service.startBatch();
        Instant t1 = Instant.now();
        Instant t2 = t1.plusSeconds(60);
        PriceRecord oldRec = new PriceRecord("A", t1, "old");
        PriceRecord newRec = new PriceRecord("A", t2, "new");
        service.uploadChunk(batchId, List.of(oldRec, newRec));
        service.completeBatch(batchId);
        assertThat(service.getLastPrice("A")).isEqualTo(newRec);
    }

    @Test
    void cancelledBatchesDoNotAffectLastPrices() {
        String batchId = service.startBatch();
        PriceRecord rec = new PriceRecord("A", Instant.now(), "payload1");
        service.uploadChunk(batchId, List.of(rec));
        service.cancelBatch(batchId);
        assertThat(service.getLastPrice("A")).isNull();
    }

    @Test
    void invalidBatchIdsThrowExceptions() {
        String invalidId = "does-not-exist";
        assertThatThrownBy(() -> service.uploadChunk(invalidId, List.of())).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.completeBatch(invalidId)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(() -> service.cancelBatch(invalidId)).isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void uploadingMoreThan1000RecordsFails() {
        String batchId = service.startBatch();
        List<PriceRecord> records = new ArrayList<>();
        Instant now = Instant.now();
        for (int i = 0; i < 1001; i++) {
            records.add(new PriceRecord("id" + i, now, "payload" + i));
        }
        assertThatThrownBy(() -> service.uploadChunk(batchId, records)).isInstanceOf(IllegalArgumentException.class);
    }
}
