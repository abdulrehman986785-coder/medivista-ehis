package com.medivista.ehis.modules.patient;

import com.medivista.ehis.modules.patient.service.PatientService;
import com.medivista.ehis.modules.patient.service.PatientService.PatientRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

/** Unit tests for Patient Registration. */
class PatientServiceTest {

    private PatientService service;

    @BeforeEach
    void setUp() {
        service = new PatientService();
    }

    @Test
    void saveAndFindRoundTrip() {
        PatientRecord rec = new PatientRecord("r1", "tenant-a", "ACTIVE", LocalDateTime.now());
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
        var rec = new PatientRecord("b1", "t1", "DRAFT", LocalDateTime.now());
        var result = service.processBatch1("t1", List.of(rec));
        assertEquals(1, result.processed());
    }
}
