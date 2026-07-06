package com.medivista.ehis.parser.claim.model;

import com.medivista.ehis.common.binary.FormatHeader;
import java.util.List;
import java.util.Map;

public record InsuranceClaimPackageDocument(FormatHeader header, List<InsuranceClaimPackageSection> sections,
        Map<Integer, byte[]> payloads) {
    public int sectionCount() { return sections.size(); }
}
