package com.medivista.ehis.parser.imaging.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record ImagingMetadataDocument(FormatHeader header, List<ImagingMetadataSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
