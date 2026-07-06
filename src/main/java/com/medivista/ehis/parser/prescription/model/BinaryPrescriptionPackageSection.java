package com.medivista.ehis.parser.prescription.model;

import java.util.Objects;

public record BinaryPrescriptionPackageSection(int index, int type, int encoding, long offset, int length, String name) {
    public BinaryPrescriptionPackageSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
