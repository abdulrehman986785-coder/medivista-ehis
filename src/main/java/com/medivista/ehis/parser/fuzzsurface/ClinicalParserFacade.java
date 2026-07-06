package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

/**
 * Unified clinical parser facade for fuzz-surface ingress routing.
 */
public final class ClinicalParserFacade {

    private final ClinicalChargeReconciliationParser chargeReconciliation = new ClinicalChargeReconciliationParser();
    private final ClinicalAuditLogReplayParser auditLogReplay = new ClinicalAuditLogReplayParser();

    public Object parse(ClinicalInputType type, byte[] data) throws BinaryParseException {
        return switch (type) {
            case CHARGE_RECONCILIATION -> chargeReconciliation.parse(data);
            case AUDIT_LOG_REPLAY -> auditLogReplay.parse(data);
            default -> auditLogReplay.parse(data);
        };
    }
}
