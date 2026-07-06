package com.medivista.ehis.parser.notes.model;

import java.util.Objects;

public record ClinicalNotesSection(int index, int type, int encoding, long offset, int length, String name) {
    public ClinicalNotesSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
