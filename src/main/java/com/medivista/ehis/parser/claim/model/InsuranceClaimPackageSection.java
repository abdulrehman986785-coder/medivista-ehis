package com.medivista.ehis.parser.claim.model;

import java.util.Objects;

public record InsuranceClaimPackageSection(int index, int type, int encoding, long offset, int length, String name) {
    public InsuranceClaimPackageSection {
        Objects.requireNonNull(name, "name");
    }

    public boolean isMetadata() { return type == 1; }
    public boolean isClinical() { return type == 2; }
}
