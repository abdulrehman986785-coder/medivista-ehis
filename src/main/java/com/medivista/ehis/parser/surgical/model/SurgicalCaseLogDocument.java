package com.medivista.ehis.parser.surgical.model;

import com.medivista.ehis.parser.surgical.SurgicalCaseLogParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record SurgicalCaseLogDocument(ExtendedHeader header, List<String> stringPool,
        List<SurgicalCaseLogSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
