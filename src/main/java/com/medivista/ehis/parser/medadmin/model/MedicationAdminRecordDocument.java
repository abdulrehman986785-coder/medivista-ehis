package com.medivista.ehis.parser.medadmin.model;

import com.medivista.ehis.parser.medadmin.MedicationAdminRecordParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record MedicationAdminRecordDocument(ExtendedHeader header, List<String> stringPool,
        List<MedicationAdminRecordSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
