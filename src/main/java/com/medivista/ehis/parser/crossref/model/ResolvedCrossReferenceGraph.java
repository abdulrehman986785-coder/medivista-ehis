package com.medivista.ehis.parser.crossref.model;

import com.medivista.ehis.parser.crossref.CrossReferenceGraphParser;

import java.util.List;
import java.util.Map;

public record ResolvedCrossReferenceGraph(
        CrossReferenceGraphParser.ExtendedHeader header,
        List<String> stringPool,
        List<CrossReferenceGraphSection> sections,
        List<Edge> edges,
        Map<Integer, Integer> canonicalIds) {

    public record Edge(int fromSection, int toSection, int flags) {}
}
