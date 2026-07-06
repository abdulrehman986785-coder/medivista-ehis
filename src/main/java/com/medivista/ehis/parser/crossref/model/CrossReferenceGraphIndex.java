package com.medivista.ehis.parser.crossref.model;

import com.medivista.ehis.parser.crossref.CrossReferenceGraphParser;

import java.util.List;
import java.util.Map;

public record CrossReferenceGraphIndex(
        CrossReferenceGraphParser.ExtendedHeader header,
        Map<Integer, List<Integer>> adjacency,
        Map<Integer, String> labels,
        Map<Integer, Integer> canonicalIds) {}
