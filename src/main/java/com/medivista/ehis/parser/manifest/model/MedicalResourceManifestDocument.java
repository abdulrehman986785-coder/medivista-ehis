package com.medivista.ehis.parser.manifest.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record MedicalResourceManifestDocument(FormatHeader header, List<MedicalResourceManifestSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
