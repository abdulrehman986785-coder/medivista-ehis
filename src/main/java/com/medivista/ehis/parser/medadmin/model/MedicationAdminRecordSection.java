package com.medivista.ehis.parser.medadmin.model;

import java.util.Objects;
import java.util.Set;

public record MedicationAdminRecordSection(int id, int type, String name, long offset, int length,
        int xref, int flags, Set<Integer> dependencies) {
    public MedicationAdminRecordSection {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(dependencies, "dependencies");
    }
}
