package com.medivista.ehis.parser.crossref.model;

import com.medivista.ehis.parser.crossref.CrossReferenceGraphParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record CrossReferenceGraphDocument(ExtendedHeader header, List<String> stringPool,
        List<CrossReferenceGraphSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
