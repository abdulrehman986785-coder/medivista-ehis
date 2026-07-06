package com.medivista.ehis.parser.surgical.model;

import java.util.Objects;
import java.util.Set;

public record SurgicalCaseLogSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public SurgicalCaseLogSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
