package com.medivista.ehis.parser.notes.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record ClinicalNotesDocument(FormatHeader header, List<ClinicalNotesSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
