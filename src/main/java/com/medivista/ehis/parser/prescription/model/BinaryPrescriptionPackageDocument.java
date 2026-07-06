package com.medivista.ehis.parser.prescription.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record BinaryPrescriptionPackageDocument(FormatHeader header, List<BinaryPrescriptionPackageSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
