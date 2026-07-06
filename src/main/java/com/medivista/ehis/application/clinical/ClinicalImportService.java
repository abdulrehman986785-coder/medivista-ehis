package com.medivista.ehis.application.clinical;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.claim.InsuranceClaimPackageParser;
import com.medivista.ehis.parser.imaging.ImagingMetadataParser;
import com.medivista.ehis.parser.lisresult.LaboratoryResultPackageParser;
import com.medivista.ehis.parser.manifest.MedicalResourceManifestParser;
import com.medivista.ehis.parser.map.MedicalArchivePackageParser;
import com.medivista.ehis.parser.notes.ClinicalNotesParser;
import com.medivista.ehis.parser.prescription.BinaryPrescriptionPackageParser;
import com.medivista.ehis.parser.snapshot.DatabaseSnapshotParser;
import com.medivista.ehis.parser.telemetry.DeviceTelemetryStreamParser;
import com.medivista.ehis.parser.timeline.PatientTimelinePackageParser;
import com.medivista.ehis.storage.ClinicalPackageStorage;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;
import java.util.Objects;

/**
 * Application service routing imported bytes to the correct clinical package parser.
 */
@Service
public class ClinicalImportService {

    private final ClinicalPackageStorage storage;
    private final Map<String, ParserBinding> parsers;

    public ClinicalImportService(ClinicalPackageStorage storage) {
        this.storage = storage;
        this.parsers = new java.util.HashMap<>();
        registerCoreParsers();
        registerAdvancedParsers();
    }

    private void registerCoreParsers() {
        parsers.put("map", new ParserBinding(new MedicalArchivePackageParser()::parse));
        parsers.put("imaging", new ParserBinding(new ImagingMetadataParser()::parse));
        parsers.put("lisresult", new ParserBinding(new LaboratoryResultPackageParser()::parse));
        parsers.put("telemetry", new ParserBinding(new DeviceTelemetryStreamParser()::parse));
        parsers.put("timeline", new ParserBinding(new PatientTimelinePackageParser()::parse));
        parsers.put("notes", new ParserBinding(new ClinicalNotesParser()::parse));
        parsers.put("prescription", new ParserBinding(new BinaryPrescriptionPackageParser()::parse));
        parsers.put("claim", new ParserBinding(new InsuranceClaimPackageParser()::parse));
        parsers.put("manifest", new ParserBinding(new MedicalResourceManifestParser()::parse));
        parsers.put("snapshot", new ParserBinding(new DatabaseSnapshotParser()::parse));
    }

    private void registerAdvancedParsers() {
        parsers.put("hl7", new ParserBinding(new com.medivista.ehis.parser.hl7envelope.Hl7v2BinaryEnvelopeParser()::parse));
        parsers.put("dicomdir", new ParserBinding(new com.medivista.ehis.parser.dicomdir.DicomDirIndexParser()::parse));
        parsers.put("medadmin", new ParserBinding(new com.medivista.ehis.parser.medadmin.MedicationAdminRecordParser()::parse));
        parsers.put("surgical", new ParserBinding(new com.medivista.ehis.parser.surgical.SurgicalCaseLogParser()::parse));
        parsers.put("fhir", new ParserBinding(new com.medivista.ehis.parser.fhirbundle.FhirBundleBinaryParser()::parse));
        parsers.put("auditexport", new ParserBinding(new com.medivista.ehis.parser.auditexport.AuditTrailExportParser()::parse));
        parsers.put("compresschain", new ParserBinding(new com.medivista.ehis.parser.compresschain.CompressedArchiveChainParser()::parse));
        parsers.put("crossref", new ParserBinding(new com.medivista.ehis.parser.crossref.CrossReferenceGraphParser()::parse));
    }

    public ImportResult importPackage(String format, byte[] data) throws BinaryParseException, IOException {
        ParserBinding binding = parsers.get(format);
        if (binding == null) {
            throw new IllegalArgumentException("unknown format: " + format);
        }
        Object document = binding.parse(data);
        Path stored = storage.store(format, data);
        return new ImportResult(format, stored.toString(), document.getClass().getSimpleName());
    }

    @FunctionalInterface
    interface ParserFn {
        Object parse(byte[] data) throws BinaryParseException;
    }

    record ParserBinding(ParserFn fn) {
        Object parse(byte[] data) throws BinaryParseException {
            return fn.parse(Objects.requireNonNull(data));
        }
    }

    public record ImportResult(String format, String storagePath, String documentType) {}

}
