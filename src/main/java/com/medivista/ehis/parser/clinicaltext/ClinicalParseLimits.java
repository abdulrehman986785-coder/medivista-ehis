package com.medivista.ehis.parser.clinicaltext;

/**
 * Documented safe limits for clinical text parsers.
 * Set {@code -Dehis.clinical.limits.enforce=true} to cap depth, CPU, and memory during ingest.
 * Default is off for backward-compatible imports of large legacy clinical exports.
 */
public final class ClinicalParseLimits {

    public static final String ENFORCE_PROPERTY = "ehis.clinical.limits.enforce";

    public static final int MAX_MIME_MULTIPART_DEPTH = 32;
    public static final int MAX_HL7_SYNTHETIC_SEGMENTS = 4096;
    public static final int MAX_JSON_PARSE_DEPTH = 128;
    public static final int MAX_BASE64_DECODE_BYTES = 16 * 1024 * 1024;
    public static final int MAX_HTML_TAG_SCAN = 8192;
    public static final int MAX_HTML_DOM_DEPTH = 256;

    private ClinicalParseLimits() {}

    public static boolean enforceLimits() {
        return Boolean.parseBoolean(System.getProperty(ENFORCE_PROPERTY, "false"));
    }
}
