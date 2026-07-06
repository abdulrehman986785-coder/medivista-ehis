package com.medivista.ehis.application.clinical;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.map.MedicalArchivePackageParser;
import com.medivista.ehis.parser.hl7envelope.Hl7v2BinaryEnvelopeParser;
import com.medivista.ehis.parser.fhirbundle.FhirBundleBinaryParser;
import com.medivista.ehis.parser.compresschain.CompressedArchiveChainCompactor;
import com.medivista.ehis.parser.compresschain.CompressedArchiveChainParser;
import com.medivista.ehis.parser.compresschain.CompressedArchiveChainSerializer;
import com.medivista.ehis.parser.compresschain.CompressedArchiveChainValidator;
import com.medivista.ehis.parser.compresschain.model.CompressedArchiveChainDocument;
import com.medivista.ehis.parser.crossref.CrossReferenceGraphParser;
import com.medivista.ehis.parser.crossref.CrossReferenceGraphSerializer;
import com.medivista.ehis.parser.crossref.CrossReferenceGraphValidator;
import com.medivista.ehis.parser.crossref.CrossReferenceIndexBuilder;
import com.medivista.ehis.parser.crossref.CrossReferenceResolver;
import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphDocument;
import com.medivista.ehis.parser.imaging.ImagingMetadataParser;
import com.medivista.ehis.parser.lisresult.LaboratoryResultPackageParser;
import com.medivista.ehis.parser.clinicaltext.ClinicalMimeEnvelopeParser;
import com.medivista.ehis.parser.clinicaltext.ClinicalJsonBundleParser;
import com.medivista.ehis.parser.clinicaltext.ClinicalHl7TextParser;
import com.medivista.ehis.parser.clinicaltext.ClinicalCsvIngestParser;
import com.medivista.ehis.parser.clinicaltext.ClinicalHtmlDomParser;
import com.medivista.ehis.parser.notes.ClinicalNotesParser;
import com.medivista.ehis.parser.auditexport.AuditTrailExportParser;
import com.medivista.ehis.parser.telemetry.DeviceTelemetryStreamParser;
import com.medivista.ehis.parser.snapshot.DatabaseSnapshotAssembler;
import com.medivista.ehis.parser.snapshot.DatabaseSnapshotFinalizer;
import com.medivista.ehis.parser.snapshot.DatabaseSnapshotParser;
import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotDocument;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Optional;

/**
 * Auto-detects clinical package format from magic bytes and routes to the correct parser.
 * Exercises multi-parser dispatch — high fuzz depth across the platform.
 */
public final class CompositeClinicalIngestPipeline {

    private static final byte[][] MAGICS = {
            "EHMP".getBytes(StandardCharsets.US_ASCII),
            "EHL7".getBytes(StandardCharsets.US_ASCII),
            "EFHR".getBytes(StandardCharsets.US_ASCII),
            "ECMP".getBytes(StandardCharsets.US_ASCII),
            "EXRF".getBytes(StandardCharsets.US_ASCII),
            "EIMG".getBytes(StandardCharsets.US_ASCII),
            "ELRP".getBytes(StandardCharsets.US_ASCII),
            "ECM0".getBytes(StandardCharsets.US_ASCII),
            "ECJS".getBytes(StandardCharsets.US_ASCII),
            "ECH7".getBytes(StandardCharsets.US_ASCII),
            "ECCV".getBytes(StandardCharsets.US_ASCII),
            "EHCL".getBytes(StandardCharsets.US_ASCII),
            "EDBS".getBytes(StandardCharsets.US_ASCII),
            "ETLM".getBytes(StandardCharsets.US_ASCII),
            "ECNT".getBytes(StandardCharsets.US_ASCII),
            "EAUD".getBytes(StandardCharsets.US_ASCII),
    };

    public Object ingest(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 4) {
            throw new BinaryParseException("too short");
        }
        byte[] head = Arrays.copyOf(data, 4);
        Optional<String> magic = detectMagic(head);
        if (magic.isEmpty()) {
            throw new BinaryParseException("unknown format");
        }
        Object parsed = switch (magic.get()) {
            case "EHMP" -> new MedicalArchivePackageParser().parse(data);
            case "EHL7" -> new Hl7v2BinaryEnvelopeParser().parse(data);
            case "EFHR" -> new FhirBundleBinaryParser().parse(data);
            case "ECMP" -> new CompressedArchiveChainParser().parse(data);
            case "EXRF" -> new CrossReferenceGraphParser().parse(data);
            case "EIMG" -> new ImagingMetadataParser().parse(data);
            case "ELRP" -> new LaboratoryResultPackageParser().parse(data);
            case "ECM0" -> ClinicalMimeEnvelopeParser.parse(data);
            case "ECJS" -> ClinicalJsonBundleParser.parse(data);
            case "ECH7" -> ClinicalHl7TextParser.parse(data);
            case "ECCV" -> ClinicalCsvIngestParser.parse(data);
            case "EHCL" -> ClinicalHtmlDomParser.parse(data);
            case "EDBS" -> new DatabaseSnapshotParser().parse(data);
            case "ETLM" -> new DeviceTelemetryStreamParser().parse(data);
            case "ECNT" -> new ClinicalNotesParser().parse(data);
            case "EAUD" -> new AuditTrailExportParser().parse(data);
            default -> throw new BinaryParseException("unsupported");
        };
        finalizeIngest(magic.get(), data, parsed);
        return parsed;
    }

    private void finalizeIngest(String magic, byte[] data, Object parsed) throws BinaryParseException {
        switch (magic) {
            case "EXRF" -> {
                CrossReferenceGraphDocument graph = (CrossReferenceGraphDocument) parsed;
                new CrossReferenceGraphValidator().validate(graph);
                var resolved = CrossReferenceResolver.resolve(graph);
                var index = CrossReferenceIndexBuilder.build(resolved);
                CrossReferenceGraphSerializer.serialize(index);
            }
            case "ECMP" -> {
                CompressedArchiveChainDocument archive = (CompressedArchiveChainDocument) parsed;
                new CompressedArchiveChainValidator().validate(archive);
                var compacted = CompressedArchiveChainCompactor.compact(archive);
                CompressedArchiveChainSerializer.serialize(compacted);
            }
            case "EDBS" -> {
                DatabaseSnapshotDocument snapshot = (DatabaseSnapshotDocument) parsed;
                var assembled = DatabaseSnapshotAssembler.assemble(snapshot);
                DatabaseSnapshotFinalizer.finalizeSnapshot(assembled);
            }
            default -> { }
        }
    }

    private Optional<String> detectMagic(byte[] head) {
        for (byte[] m : MAGICS) {
            if (Arrays.equals(head, m)) {
                return Optional.of(new String(m, StandardCharsets.US_ASCII));
            }
        }
        return Optional.empty();
    }
}
