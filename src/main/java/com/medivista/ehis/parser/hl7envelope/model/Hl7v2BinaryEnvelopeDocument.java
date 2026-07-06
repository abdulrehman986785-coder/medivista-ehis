package com.medivista.ehis.parser.hl7envelope.model;

import com.medivista.ehis.parser.hl7envelope.Hl7v2BinaryEnvelopeParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record Hl7v2BinaryEnvelopeDocument(ExtendedHeader header, List<String> stringPool,
        List<Hl7v2BinaryEnvelopeSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
