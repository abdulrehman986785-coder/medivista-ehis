package com.medivista.ehis.parser.snapshot.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record DatabaseSnapshotDocument(FormatHeader header, List<DatabaseSnapshotSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
