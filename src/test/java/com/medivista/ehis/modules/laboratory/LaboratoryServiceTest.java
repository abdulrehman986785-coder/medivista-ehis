package com.medivista.ehis.modules.laboratory;

import com.medivista.ehis.modules.laboratory.service.LaboratoryService;
import com.medivista.ehis.modules.laboratory.service.LaboratoryService.LaboratoryRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Laboratory Information System. */
class LaboratoryServiceTest {

    private LaboratoryService service;

    @BeforeEach
    void setUp() {
        service = new LaboratoryService();
    }

    @Test
    void saveAndFindRoundTrip() {
        LaboratoryRecord rec = new LaboratoryRecord("r1", "tenant-a", "ACTIVE", LocalDateTime.now());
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
        var rec = new LaboratoryRecord("b1", "t1", "DRAFT", LocalDateTime.now());
        var result = service.processBatch1("t1", List.of(rec));
        assertEquals(1, result.processed());
    }
}
