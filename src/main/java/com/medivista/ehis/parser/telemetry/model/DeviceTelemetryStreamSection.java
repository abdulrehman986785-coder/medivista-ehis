package com.medivista.ehis.parser.telemetry.model;

import java.util.Objects;

public record DeviceTelemetryStreamSection(int index, int type, int encoding, long offset, int length, String name) {
    public DeviceTelemetryStreamSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
