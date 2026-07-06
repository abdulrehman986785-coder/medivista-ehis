package com.medivista.ehis.parser.compresschain.model;

import java.util.Objects;
import java.util.Set;

public record CompressedArchiveChainSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public CompressedArchiveChainSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
