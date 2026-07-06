package com.medivista.ehis.parser.clinicaltext;

/**
 * Test helper for toggling clinical parser limit enforcement.
 */
public final class ClinicalParserTestSupport {

    private ClinicalParserTestSupport() {}

    public static void withEnforcedLimits(Runnable action) {
        String key = ClinicalParseLimits.ENFORCE_PROPERTY;
        String previous = System.getProperty(key);
        System.setProperty(key, "true");
        try {
            action.run();
        } finally {
            if (previous == null) {
                System.clearProperty(key);
            } else {
                System.setProperty(key, previous);
            }
        }
    }

    public static void withLimitsDisabled(Runnable action) {
        String key = ClinicalParseLimits.ENFORCE_PROPERTY;
        String previous = System.getProperty(key);
        System.clearProperty(key);
        try {
            action.run();
        } finally {
            if (previous != null) {
                System.setProperty(key, previous);
            }
        }
    }
}
