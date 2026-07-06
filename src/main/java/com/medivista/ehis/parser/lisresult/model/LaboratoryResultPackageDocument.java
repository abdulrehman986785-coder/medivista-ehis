package com.medivista.ehis.parser.lisresult.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record LaboratoryResultPackageDocument(FormatHeader header, List<LaboratoryResultPackageSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
