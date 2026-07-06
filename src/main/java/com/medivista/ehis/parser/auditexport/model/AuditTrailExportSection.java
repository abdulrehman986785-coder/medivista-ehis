package com.medivista.ehis.parser.auditexport.model;

import java.util.Objects;
import java.util.Set;

public record AuditTrailExportSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public AuditTrailExportSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
