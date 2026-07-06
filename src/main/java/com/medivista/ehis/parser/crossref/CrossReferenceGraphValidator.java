package com.medivista.ehis.parser.crossref;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphDocument;
import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphSection;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class CrossReferenceGraphValidator {
    public void validate(CrossReferenceGraphDocument document) throws BinaryParseException {
        validateExtendedHeader(document.header());
        validateDependencyGraph(document.sections());
    }

    public void validateExtendedHeader(CrossReferenceGraphParser.ExtendedHeader h) throws BinaryParseException {
        if (h.version() < 1 || h.version() > 4) {
            throw new BinaryParseException("unsupported version");
        }
        if (h.stringPoolOffset() > 0 && h.stringPoolSize() == 0) {
            throw new BinaryParseException("pool offset without size");
        }
    }

    public void validateDependencyGraph(List<CrossReferenceGraphSection> sections) throws BinaryParseException {
        Set<Integer> ids = new HashSet<>();
        sections.forEach(s -> ids.add(s.id()));
        for (CrossReferenceGraphSection s : sections) {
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
