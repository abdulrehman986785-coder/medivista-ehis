package com.medivista.ehis.parser.clinicaltext;

import java.util.Optional;

public final class ClinicalTextRecord {
    private String patientId;
    private String mrn;
    private String displayName;
    private String email;
    private String phone;
    private String sourceChannel;

    public Optional<String> patientId() {
        return Optional.ofNullable(patientId);
    }

    public Optional<String> mrn() {
        return Optional.ofNullable(mrn);
    }

    public Optional<String> displayName() {
        return Optional.ofNullable(displayName);
    }

    public Optional<String> email() {
        return Optional.ofNullable(email);
    }

    public Optional<String> phone() {
        return Optional.ofNullable(phone);
    }

    public void setPatientId(String patientId) {
        this.patientId = patientId;
    }

    public void setMrn(String mrn) {
        this.mrn = mrn;
    }

    public void setDisplayName(String displayName) {
        this.displayName = displayName;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public void setSourceChannel(String sourceChannel) {
        this.sourceChannel = sourceChannel;
    }

    public boolean hasMinimumIdentity() {
        return (email != null && !email.isBlank())
                || (phone != null && !phone.isBlank())
                || (displayName != null && !displayName.isBlank())
                || (mrn != null && !mrn.isBlank());
    }
}
