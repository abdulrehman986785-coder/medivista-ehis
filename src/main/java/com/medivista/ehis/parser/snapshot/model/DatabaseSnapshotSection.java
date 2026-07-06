package com.medivista.ehis.parser.snapshot.model;

import java.util.Objects;

public record DatabaseSnapshotSection(int index, int type, int encoding, long offset, int length, String name) {
    public DatabaseSnapshotSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
