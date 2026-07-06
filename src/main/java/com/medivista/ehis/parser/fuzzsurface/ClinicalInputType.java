package com.medivista.ehis.parser.fuzzsurface;

/** Typed clinical ingress payloads routed through {@link ClinicalParserFacade}. */
public enum ClinicalInputType {
    WEBHOOK_PAYLOAD,
    OAUTH_CALLBACK,
    SUPPORT_EMAIL_MIME,
    CHARGE_IMPORT_CSV,
    CHARGE_RECONCILIATION,
    NOTIFICATION_TEMPLATE,
    WORKFLOW_RULE_DSL,
    AUDIT_LOG_REPLAY
}
