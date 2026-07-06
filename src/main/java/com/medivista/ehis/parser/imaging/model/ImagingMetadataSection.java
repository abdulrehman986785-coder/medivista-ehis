package com.medivista.ehis.parser.imaging.model;

import java.util.Objects;

public record ImagingMetadataSection(int index, int type, int encoding, long offset, int length, String name) {
    public ImagingMetadataSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
