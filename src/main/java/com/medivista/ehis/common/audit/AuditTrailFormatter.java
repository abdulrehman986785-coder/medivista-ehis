package com.medivista.ehis.common.audit;

import org.springframework.stereotype.Component;

/** Structured audit trail formatters for HIPAA-aligned logging. */
@Component
public class AuditTrailFormatter {

    public String formatEntry(String actor, String action, String resource) {
        return actor + "|" + action + "|" + resource + "|" + System.currentTimeMillis();
    }
}
