package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

/**
 * Unified dispatch for the EHIS fuzz-surface ingestion paths (see also {@link ClinicalFuzzEntryPoints}).
 */
public final class EhispFuzzSurface {

    private EhispFuzzSurface() {}

    public static void patientSnapshotFeed(byte[] data) throws BinaryParseException {
        new PatientSnapshotFeedSession().ingestFrame(data);
    }

    public static void auditTrailReplay(byte[] data) throws BinaryParseException {
        new ClinicalAuditReplayEngine().replay(data);
    }

    public static void talentRfqImport(byte[] data) throws BinaryParseException {
        new ClinicalTalentRfqDecoder().decode(data);
    }

    public static void chargeReconciliation(byte[] data) throws BinaryParseException {
        new ClinicalChargeReconciliationParser().parse(data);
    }

    public static void rateSheetImport(byte[] data) throws BinaryParseException {
        new ClinicalRateSheetImportEngine().importGrid(data);
    }

    public static void archiveMerge(byte[] data) throws BinaryParseException {
        new EhmpArchiveMergeCoordinator().merge(data);
    }

    public static void pagePackUnpack(byte[] data) throws BinaryParseException {
        new ClinicalPagePackCodec().unpack(data);
    }

    public static void sheetDeltaApply(byte[] data) throws BinaryParseException {
        new ClinicalSheetDeltaCodec().apply(data);
    }

    public static void spkgXmlArchive(byte[] data) throws BinaryParseException {
        new ClinicalSpkgXmlArchiveParser().parse(data);
    }

    public static void routeTableScan(byte[] data) throws BinaryParseException {
        new ClinicalRouteTableScanner().scan(data);
    }

    public static void notifyMime(byte[] data) throws BinaryParseException {
        new ClinicalNotifyMimeOrchestrator().execute(data);
    }
}
