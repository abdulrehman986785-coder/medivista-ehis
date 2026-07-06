package com.medivista.ehis.parser.timeline.model;

import java.util.Objects;

public record PatientTimelinePackageSection(int index, int type, int encoding, long offset, int length, String name) {
    public PatientTimelinePackageSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
