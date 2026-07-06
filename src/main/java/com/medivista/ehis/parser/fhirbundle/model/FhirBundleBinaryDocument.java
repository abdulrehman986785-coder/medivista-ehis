package com.medivista.ehis.parser.fhirbundle.model;

import com.medivista.ehis.parser.fhirbundle.FhirBundleBinaryParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record FhirBundleBinaryDocument(ExtendedHeader header, List<String> stringPool,
        List<FhirBundleBinarySection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
