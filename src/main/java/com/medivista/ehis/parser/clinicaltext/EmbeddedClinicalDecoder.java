package com.medivista.ehis.parser.clinicaltext;

import com.medivista.ehis.common.binary.BinaryParseException;

/**
 * Routes embedded clinical text payloads inside EHMP/EH* binary section types.
 */
public final class EmbeddedClinicalDecoder {

    private EmbeddedClinicalDecoder() {}

    public static void decodeSection(int sectionType, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) {
            return;
        }
        switch (sectionType) {
            case 6 -> ClinicalMimeEnvelopeParser.parseEmbedded(payload);
            case 7 -> ClinicalJsonBundleParser.parseEmbedded(payload);
            case 8 -> ClinicalHl7TextParser.parseEmbedded(payload);
            case 9 -> ClinicalCsvIngestParser.parseEmbedded(payload);
            default -> { }
        }
    }
}
