package com.medivista.ehis.parser.clinicaltext;

import com.medivista.ehis.common.binary.BinaryParseException;

@FunctionalInterface
interface ClinicalParseAction {
    void run(ClinicalParseResult result) throws Exception;
}

/** Shared LeadForge-style safe parse wrapper for clinical text entry points. */
final class ClinicalParseSupport {

    private ClinicalParseSupport() {}

    static ClinicalParseResult safeParse(ClinicalParseAction action) {
        ClinicalParseResult result = new ClinicalParseResult();
        try {
            action.run(result);
        } catch (BinaryParseException e) {
            result.error(e.getMessage());
        } catch (RuntimeException e) {
            if (ClinicalParseLimits.enforceLimits()) {
                result.error(e.getClass().getSimpleName() + ": " + e.getMessage());
            } else {
                throw e;
            }
        } catch (Error e) {
            if (ClinicalParseLimits.enforceLimits()) {
                result.error(e.getClass().getSimpleName());
            } else {
                throw e;
            }
        } catch (Exception e) {
            result.error(e.getClass().getSimpleName() + ": " + e.getMessage());
        }
        return result;
    }
}
