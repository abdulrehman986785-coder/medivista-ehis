package com.medivista.ehis.parser.map.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record MedicalArchivePackageDocument(FormatHeader header, List<MedicalArchivePackageSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
