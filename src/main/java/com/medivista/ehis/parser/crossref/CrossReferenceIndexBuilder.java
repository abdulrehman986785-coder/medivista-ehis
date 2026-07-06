package com.medivista.ehis.parser.crossref;

import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphIndex;
import com.medivista.ehis.parser.crossref.model.ResolvedCrossReferenceGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Builds lookup indexes over a resolved cross-reference graph for export and audit replay. */
public final class CrossReferenceIndexBuilder {

    private CrossReferenceIndexBuilder() {}

    public static CrossReferenceGraphIndex build(ResolvedCrossReferenceGraph graph) {
        Map<Integer, List<Integer>> adjacency = new HashMap<>();
        for (ResolvedCrossReferenceGraph.Edge edge : graph.edges()) {
            adjacency.computeIfAbsent(edge.fromSection(), k -> new ArrayList<>()).add(edge.toSection());
        }
        Map<Integer, String> labels = new HashMap<>();
        graph.sections().forEach(s -> labels.put(s.id(), s.name()));
        return new CrossReferenceGraphIndex(graph.header(), adjacency, labels, graph.canonicalIds());
    }
}
