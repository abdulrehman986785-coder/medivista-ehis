package com.medivista.ehis.modules.emr;

import com.medivista.ehis.modules.emr.service.EmrService;
import com.medivista.ehis.modules.emr.service.EmrService.EmrRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Electronic Medical Records. */
class EmrServiceTest {

    private EmrService service;

    @BeforeEach
    void setUp() {
        service = new EmrService();
    }

    @Test
    void saveAndFindRoundTrip() {
        EmrRecord rec = new EmrRecord("r1", "tenant-a", "ACTIVE", LocalDateTime.now());
        service.save("tenant-a", rec);
        assertTrue(service.findById("tenant-a", "r1").isPresent());
    }

    @Test
    void validationRejectsMissingFacility() {
        var outcome = service.validateRule1(Map.of("status", "ACTIVE"));
        assertFalse(outcome.valid());
    }

    @Test
    void batchProcessingCountsRecords() {
        var rec = new EmrRecord("b1", "t1", "DRAFT", LocalDateTime.now());
        var result = service.processBatch1("t1", List.of(rec));
        assertEquals(1, result.processed());
    }
}
