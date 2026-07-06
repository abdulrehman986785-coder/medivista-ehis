package com.medivista.ehis.parser.hl7envelope;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.hl7envelope.model.Hl7v2BinaryEnvelopeSection;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class Hl7v2BinaryEnvelopeValidator {
    public void validateExtendedHeader(Hl7v2BinaryEnvelopeParser.ExtendedHeader h) throws BinaryParseException {
        if (h.version() < 1 || h.version() > 4) {
            throw new BinaryParseException("unsupported version");
        }
        if (h.stringPoolOffset() > 0 && h.stringPoolSize() == 0) {
            throw new BinaryParseException("pool offset without size");
        }
    }

    public void validateDependencyGraph(List<Hl7v2BinaryEnvelopeSection> sections) throws BinaryParseException {
        Set<Integer> ids = new HashSet<>();
        sections.forEach(s -> ids.add(s.id()));
        for (Hl7v2BinaryEnvelopeSection s : sections) {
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
