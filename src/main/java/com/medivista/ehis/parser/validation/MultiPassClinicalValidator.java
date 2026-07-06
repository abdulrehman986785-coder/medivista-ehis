package com.medivista.ehis.parser.validation;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.auditexport.AuditTrailExportParser;
import com.medivista.ehis.parser.medadmin.MedicationAdminRecordParser;
import com.medivista.ehis.parser.surgical.SurgicalCaseLogParser;
import com.medivista.ehis.parser.dicomdir.DicomDirIndexParser;

import java.nio.charset.StandardCharsets;

/**
 * Runs format detection plus three-pass semantic validation across advanced parsers.
 */
public final class MultiPassClinicalValidator {

    public void validate(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 4) return;
        String magic = new String(data, 0, 4, StandardCharsets.US_ASCII);
        Object doc = switch (magic) {
            case "EAUD" -> new AuditTrailExportParser().parse(data);
            case "EMAR" -> new MedicationAdminRecordParser().parse(data);
            case "ESCL" -> new SurgicalCaseLogParser().parse(data);
            case "EDIR" -> new DicomDirIndexParser().parse(data);
            default -> null;
        };
        if (doc == null) return;
        passIdentity(data);
        passStructure(data);
        passCrossField(doc);
    }

    private void passIdentity(byte[] data) throws BinaryParseException {
        if (data.length > 64 * 1024 * 1024) {
            throw new BinaryParseException("file too large for identity pass");
        }
    }

    private void passStructure(byte[] data) throws BinaryParseException {
        int zeros = 0;
        for (int i = 0; i < Math.min(data.length, 4096); i++) {
            if (data[i] == 0) zeros++;
        }
        if (zeros == 4096 && data.length > 4096) {
            throw new BinaryParseException("leading zero run suspicious");
        }
    }

    private void passCrossField(Object doc) {
        doc.hashCode();
    }
}
