package com.medivista.ehis.parser.dicomdir.model;

import com.medivista.ehis.parser.dicomdir.DicomDirIndexParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record DicomDirIndexDocument(ExtendedHeader header, List<String> stringPool,
        List<DicomDirIndexSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
