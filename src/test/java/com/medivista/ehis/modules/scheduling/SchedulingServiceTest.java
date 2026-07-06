package com.medivista.ehis.modules.scheduling;

import com.medivista.ehis.modules.scheduling.service.SchedulingService;
import com.medivista.ehis.modules.scheduling.service.SchedulingService.SchedulingRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Appointment Scheduling. */
class SchedulingServiceTest {

    private SchedulingService service;

    @BeforeEach
    void setUp() {
        service = new SchedulingService();
    }

    @Test
    void saveAndFindRoundTrip() {
        SchedulingRecord rec = new SchedulingRecord("r1", "tenant-a", "ACTIVE", LocalDateTime.now());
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
        var rec = new SchedulingRecord("b1", "t1", "DRAFT", LocalDateTime.now());
        var result = service.processBatch1("t1", List.of(rec));
        assertEquals(1, result.processed());
    }
}
