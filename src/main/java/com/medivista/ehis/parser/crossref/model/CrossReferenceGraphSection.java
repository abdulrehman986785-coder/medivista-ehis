package com.medivista.ehis.parser.crossref.model;

import java.util.Objects;
import java.util.Set;

public record CrossReferenceGraphSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public CrossReferenceGraphSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
