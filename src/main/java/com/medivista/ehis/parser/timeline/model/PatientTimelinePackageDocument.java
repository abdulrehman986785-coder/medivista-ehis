package com.medivista.ehis.parser.timeline.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record PatientTimelinePackageDocument(FormatHeader header, List<PatientTimelinePackageSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
