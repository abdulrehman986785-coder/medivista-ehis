package com.medivista.ehis.parser.surgical;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.surgical.model.SurgicalCaseLogSection;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class SurgicalCaseLogValidator {
    public void validateExtendedHeader(SurgicalCaseLogParser.ExtendedHeader h) throws BinaryParseException {
        if (h.version() < 1 || h.version() > 4) {
            throw new BinaryParseException("unsupported version");
        }
        if (h.stringPoolOffset() > 0 && h.stringPoolSize() == 0) {
            throw new BinaryParseException("pool offset without size");
        }
    }

    public void validateDependencyGraph(List<SurgicalCaseLogSection> sections) throws BinaryParseException {
        Set<Integer> ids = new HashSet<>();
        sections.forEach(s -> ids.add(s.id()));
        for (SurgicalCaseLogSection s : sections) {
            for (int dep : s.dependencies()) {
                if (!ids.contains(dep)) {
                    throw new BinaryParseException("missing dependency " + dep);
                }
                if (dep >= s.id()) {
                    throw new BinaryParseException("forward dependency");
                }
            }
        }
    }
}
