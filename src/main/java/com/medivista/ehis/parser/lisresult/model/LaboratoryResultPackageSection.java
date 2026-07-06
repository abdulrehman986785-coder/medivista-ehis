package com.medivista.ehis.parser.lisresult.model;

import java.util.Objects;

public record LaboratoryResultPackageSection(int index, int type, int encoding, long offset, int length, String name) {
    public LaboratoryResultPackageSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
