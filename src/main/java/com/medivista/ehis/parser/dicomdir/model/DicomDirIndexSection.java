package com.medivista.ehis.parser.dicomdir.model;

import java.util.Objects;
import java.util.Set;

public record DicomDirIndexSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public DicomDirIndexSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
