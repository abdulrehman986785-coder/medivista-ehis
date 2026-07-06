package com.medivista.ehis.parser.clinicaltext;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * LeadForge-style structured parse outcome for clinical text parsers.
 * Top-level {@code parse()} methods should return this instead of throwing.
 */
public final class ClinicalParseResult {
    private final List<String> errors = new ArrayList<>();
    private final List<String> warnings = new ArrayList<>();
    private final List<ClinicalTextRecord> records = new ArrayList<>();
    private final Map<String, byte[]> attachments = new LinkedHashMap<>();
    private int bytesConsumed;
    private int linesProcessed;

    public void error(String msg) {
        if (msg != null) {
            errors.add(msg);
        }
    }

    public void warn(String msg) {
        if (msg != null) {
            warnings.add(msg);
        }
    }

    public void addRecord(ClinicalTextRecord record) {
        if (record != null && record.hasMinimumIdentity()) {
            records.add(record);
        }
    }

    public void putAttachment(String name, byte[] body) {
        attachments.put(name, body);
    }

    public boolean hasErrors() {
        return !errors.isEmpty();
    }

    public List<String> getErrors() {
        return errors();
    }

    public List<String> getWarnings() {
        return warnings();
    }

    public List<ClinicalTextRecord> getRecords() {
        return records();
    }

    public Map<String, byte[]> finalizeAttachmentIndex() {
        Map<String, byte[]> safe = new LinkedHashMap<>();
        attachments.forEach((k, v) -> {
            if (v != null) {
                safe.put(k, v);
            }
        });
        return Map.copyOf(safe);
    }

    public List<String> errors() {
        return Collections.unmodifiableList(errors);
    }

    public List<String> warnings() {
        return Collections.unmodifiableList(warnings);
    }

    public List<ClinicalTextRecord> records() {
        return Collections.unmodifiableList(records);
    }

    public int bytesConsumed() {
        return bytesConsumed;
    }

    public void setBytesConsumed(int bytesConsumed) {
        this.bytesConsumed = bytesConsumed;
    }

    public int linesProcessed() {
        return linesProcessed;
    }

    public void setLinesProcessed(int linesProcessed) {
        this.linesProcessed = linesProcessed;
    }
}
