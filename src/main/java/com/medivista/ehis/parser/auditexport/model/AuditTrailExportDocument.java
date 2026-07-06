package com.medivista.ehis.parser.auditexport.model;

import com.medivista.ehis.parser.auditexport.AuditTrailExportParser.ExtendedHeader;

import java.util.List;
import java.util.Map;

public record AuditTrailExportDocument(ExtendedHeader header, List<String> stringPool,
        List<AuditTrailExportSection> sections, Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
