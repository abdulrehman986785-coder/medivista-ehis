package com.medivista.ehis.parser.hl7envelope.model;

import java.util.Objects;
import java.util.Set;

public record Hl7v2BinaryEnvelopeSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public Hl7v2BinaryEnvelopeSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
