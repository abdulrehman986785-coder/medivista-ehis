package com.medivista.ehis.parser.compresschain.model;

import com.medivista.ehis.parser.compresschain.CompressedArchiveChainParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record CompressedArchiveChainDocument(ExtendedHeader header, List<String> stringPool,
        List<CompressedArchiveChainSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
