package com.medivista.ehis.parser.telemetry.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record DeviceTelemetryStreamDocument(FormatHeader header, List<DeviceTelemetryStreamSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
