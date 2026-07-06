package com.medivista.ehis.parser.manifest.model;

import java.util.Objects;

public record MedicalResourceManifestSection(int index, int type, int encoding, long offset, int length, String name) {
    public MedicalResourceManifestSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
