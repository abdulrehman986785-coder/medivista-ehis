package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

/**
 * Unified dispatch for the EHIS fuzz-surface ingestion paths (see also {@link ClinicalFuzzEntryPoints}).
 */
public final class EhispFuzzSurface {

    private static final Ehmp2ArchiveParser EHMP2 = new Ehmp2ArchiveParser();
    private static final ClinicalInboundEnvelopeParser ENVELOPE = new ClinicalInboundEnvelopeParser();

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

    public static void sensorTelemetryIngest(byte[] data) throws BinaryParseException {
        new ClinicalSensorTelemetryIngestParser().parse(data);
    }

    public static void manufacturingArchiveIngest(byte[] data) throws BinaryParseException {
        new ClinicalManufacturingArchiveIngestParser().parse(data);
    }

    public static void productionBatchIngest(byte[] data) throws BinaryParseException {
        new ClinicalProductionBatchIngestParser().parse(data);
    }

    public static void formulaEvaluate(byte[] data) throws BinaryParseException {
        new ClinicalFormulaEvalEngine().evaluate(data);
    }

    public static void workbookReassemble(byte[] data) throws BinaryParseException {
        new ClinicalWorkbookReassemblyCodec().reassemble(data);
    }

    public static void rateArchiveRoute(byte[] data) throws BinaryParseException {
        if (data.length >= 4) {
            if (data[0] == 'E' && data[1] == 'T' && data[2] == 'L' && data[3] == 'M') {
                sensorTelemetryIngest(data);
                return;
            }
            if (data[0] == 'E' && data[1] == 'M' && data[2] == 'F' && data[3] == 'G') {
                manufacturingArchiveIngest(data);
                return;
            }
            if (data[0] == 'E' && data[1] == 'B' && data[2] == 'C' && data[3] == 'H') {
                productionBatchIngest(data);
                return;
            }
        }
        if ((data[0] & 1) == 0) {
            rateSheetImport(data);
        } else {
            archiveMerge(data);
        }
    }

    /** ReDoS delimited parse, fixed-width BigDecimal, and EHIS/EHMP2 envelope replay paths. */
    public static void reconciliationRoute(byte[] data) throws BinaryParseException {
        if (looksLikeFacadeIngress(data)) {
            ClinicalFuzzEntryPoints.fuzzAuditReplay(data);
        } else {
            chargeReconciliation(data);
        }
    }

    /** Route-table / MIME notify plus unified EHMP2 archive and EHIS envelope facade ingress. */
    public static void notifyPipelineRoute(byte[] data) throws BinaryParseException {
        if (looksLikeFacadeIngress(data)) {
            ClinicalFuzzEntryPoints.fuzzUnified(data);
        } else if (data.length > 0 && data[0] == 'R') {
            routeTableScan(data);
        } else {
            notifyMime(data);
        }
    }

    private static boolean looksLikeFacadeIngress(byte[] data) {
        if (data == null || data.length == 0) {
            return false;
        }
        if (EHMP2.looksLikeArchive(data) || ENVELOPE.looksLikeEnvelope(data)) {
            return true;
        }
        if (data.length >= 2 && data[0] == 0x1F && data[1] == (byte) 0x8B) {
            return true;
        }
        return data.length > 4
                && data[0] >= 0
                && data[0] < ClinicalInputType.values().length;
    }
}
