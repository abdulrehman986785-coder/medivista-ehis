package com.medivista.ehis.parser.fhirbundle.model;

import java.util.Objects;
import java.util.Set;

public record FhirBundleBinarySection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public FhirBundleBinarySection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
