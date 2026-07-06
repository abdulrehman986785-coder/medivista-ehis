package com.medivista.ehis.parser.map.model;

import java.util.Objects;

public record MedicalArchivePackageSection(int index, int type, int encoding, long offset, int length, String name) {
    public MedicalArchivePackageSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
