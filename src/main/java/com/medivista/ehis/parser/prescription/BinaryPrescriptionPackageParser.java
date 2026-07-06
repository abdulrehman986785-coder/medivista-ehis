package com.medivista.ehis.parser.prescription;


import com.medivista.ehis.common.binary.BinaryReader;
import com.medivista.ehis.parser.clinicaltext.EmbeddedClinicalDecoder;
import com.medivista.ehis.parser.clinicaltext.BasicParserDecodePipeline;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.ChecksumVerifier;
import com.medivista.ehis.common.binary.FormatHeader;
import com.medivista.ehis.common.binary.SectionDescriptor;
import com.medivista.ehis.parser.prescription.model.BinaryPrescriptionPackageDocument;
import com.medivista.ehis.parser.prescription.model.BinaryPrescriptionPackageSection;
import com.medivista.ehis.serialization.prescription.BinaryPrescriptionPackageSerializer;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Parses e-prescribing binary envelopes (ERX0 wire format).
 * Multi-stage decoder used by archive ingestion, import pipelines, and fuzz harnesses.
 */
public final class BinaryPrescriptionPackageParser {

    public static final byte[] MAGIC = "ERX0".getBytes(StandardCharsets.US_ASCII);
    public static final int MAX_SECTIONS = 256;
    public static final int MAX_SECTION_SIZE = 8 * 1024 * 1024;
    public static final int HEADER_SIZE = 32;

    private final ChecksumVerifier checksumVerifier;
    private final BinaryPrescriptionPackageValidator validator;

    public BinaryPrescriptionPackageParser() {
        this(new ChecksumVerifier(), new BinaryPrescriptionPackageValidator());
    }

    public BinaryPrescriptionPackageParser(ChecksumVerifier checksumVerifier, BinaryPrescriptionPackageValidator validator) {
        this.checksumVerifier = Objects.requireNonNull(checksumVerifier);
        this.validator = Objects.requireNonNull(validator);
    }

    /** Primary entry point — invoked by REST import and Jazzer fuzz targets. */
    public BinaryPrescriptionPackageDocument parse(byte[] data) throws BinaryParseException {
        Objects.requireNonNull(data, "data");
        if (data.length < HEADER_SIZE) {
            throw new BinaryParseException("input shorter than header");
        }
        BinaryReader reader = new BinaryReader(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN));
        FormatHeader header = readHeader(reader);
        validator.validateHeader(header);
        List<BinaryPrescriptionPackageSection> sections = readSectionTable(reader, header);
        Map<Integer, byte[]> payloads = readPayloads(reader, sections);
        BasicParserDecodePipeline.run(sections, payloads,
                s -> s.index(), s -> s.type(),
                this::auxiliaryDecodePass1, this::auxiliaryDecodePass2, this::auxiliaryDecodePass3,
                this::auxiliaryDecodePass4, this::auxiliaryDecodePass5, this::auxiliaryDecodePass6,
                this::auxiliaryDecodePass7, this::auxiliaryDecodePass8, this::auxiliaryDecodePass9,
                this::auxiliaryDecodePass10, this::auxiliaryDecodePass11, this::auxiliaryDecodePass12);
        verifyTrailingChecksum(reader, header, payloads);
        return assembleDocument(header, sections, payloads);
    }

    private FormatHeader readHeader(BinaryReader reader) throws BinaryParseException {
        byte[] magic = reader.readBytes(4);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new BinaryParseException("invalid magic for prescription");
        }
        int version = reader.readUInt16();
        int flags = reader.readUInt16();
        long created = reader.readUInt64();
        int sectionCount = reader.readUInt32AsInt();
        int headerChecksum = reader.readUInt32AsInt();
        int reserved = reader.readUInt32AsInt();
        long payloadLength = reader.readUInt32();
        FormatHeader header = new FormatHeader(magic, version, flags, created, sectionCount,
                headerChecksum, reserved, payloadLength);
        checksumVerifier.verifyHeaderChecksum(reader.buffer(), 0, HEADER_SIZE - 4, headerChecksum);
        return header;
    }

    private List<BinaryPrescriptionPackageSection> readSectionTable(BinaryReader reader, FormatHeader header)
            throws BinaryParseException {
        if (header.sectionCount() < 0 || header.sectionCount() > MAX_SECTIONS) {
            throw new BinaryParseException("section count out of range");
        }
        List<BinaryPrescriptionPackageSection> sections = new ArrayList<>(header.sectionCount());
        for (int i = 0; i < header.sectionCount(); i++) {
            int type = reader.readUInt16();
            int encoding = reader.readUInt16();
            long offset = reader.readUInt64();
            int length = reader.readUInt32AsInt();
            int nameLen = reader.readUInt16();
            if (nameLen > 512) {
                throw new BinaryParseException("section name too long");
            }
            byte[] nameBytes = reader.readBytes(nameLen);
            int pad = (4 - (nameLen % 4)) % 4;
            reader.skip(pad);
            String name = new String(nameBytes, StandardCharsets.UTF_8);
            sections.add(new BinaryPrescriptionPackageSection(i, type, encoding, offset, length, name));
            validator.validateSectionDescriptor(sections.get(i));
        }
        return sections;
    }

    private Map<Integer, byte[]> readPayloads(BinaryReader reader, List<BinaryPrescriptionPackageSection> sections)
            throws BinaryParseException {
        Map<Integer, byte[]> map = new HashMap<>();
        for (BinaryPrescriptionPackageSection section : sections) {
            if (section.length() < 0 || section.length() > MAX_SECTION_SIZE) {
                throw new BinaryParseException("section length invalid: " + section.length());
            }
            if (section.length() == 0) {
                continue;
            }
            reader.seek((int) section.offset());
            byte[] payload = reader.readBytes(section.length());
            decodeSectionPayload(section, payload);
            map.put(section.index(), payload);
        }
        return map;
    }

    private void decodeSectionPayload(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload.length == 0) return;
        int innerTag = payload[0] & 0xFF;
        switch (section.type()) {
            case 1 -> decodeMetadataSection(section, payload, innerTag);
            case 2 -> decodeClinicalSection(section, payload, innerTag);
            case 3 -> decodeAttachmentSection(section, payload, innerTag);
            case 4 -> decodeSignatureSection(section, payload, innerTag);
            case 6, 7, 8, 9 -> EmbeddedClinicalDecoder.decodeSection(section.type(), payload);
            default -> decodeGenericSection(section, payload, innerTag);
        }
    }

    private void decodeMetadataSection(BinaryPrescriptionPackageSection section, byte[] payload, int tag)
            throws BinaryParseException {
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN));
        int pairs = r.readUInt16();
        for (int i = 0; i < pairs; i++) {
            int keyLen = r.readUInt8();
            if (keyLen > 64) throw new BinaryParseException("metadata key too long");
            byte[] key = r.readBytes(keyLen);
            int valLen = r.readUInt16();
            if (valLen > 4096) throw new BinaryParseException("metadata value too long");
            r.readBytes(valLen);
        }
    }

    private void decodeClinicalSection(BinaryPrescriptionPackageSection section, byte[] payload, int tag)
            throws BinaryParseException {
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN));
        int recordCount = r.readUInt32AsInt();
        if (recordCount > 10000) throw new BinaryParseException("too many clinical records");
        for (int i = 0; i < recordCount; i++) {
            int codeLen = r.readUInt8();
            r.readBytes(codeLen);
            long ts = r.readUInt64();
            int valueType = r.readUInt8();
            int valueLen = r.readUInt16();
            if (valueLen > 65535) throw new BinaryParseException("clinical value overflow");
            r.readBytes(valueLen);
        }
    }

    private void decodeAttachmentSection(BinaryPrescriptionPackageSection section, byte[] payload, int tag)
            throws BinaryParseException {
        if (payload.length < 8) throw new BinaryParseException("attachment header missing");
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN));
        int mimeLen = r.readUInt8();
        r.readBytes(mimeLen);
        long size = r.readUInt64();
        if (size > MAX_SECTION_SIZE) throw new BinaryParseException("attachment size excessive");
    }

    private void decodeSignatureSection(BinaryPrescriptionPackageSection section, byte[] payload, int tag)
            throws BinaryParseException {
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN));
        int algo = r.readUInt8();
        int signerLen = r.readUInt16();
        if (signerLen > 256) throw new BinaryParseException("signer id too long");
        r.readBytes(signerLen);
        int sigLen = r.readUInt32AsInt();
        if (sigLen > payload.length) throw new BinaryParseException("signature length exceeds payload");
        r.readBytes(sigLen);
    }

    private void decodeGenericSection(BinaryPrescriptionPackageSection section, byte[] payload, int tag) {
        // best-effort scan for nested TLV blocks
        int pos = 1;
        while (pos + 4 <= payload.length) {
            int t = ((payload[pos] & 0xFF) << 8) | (payload[pos + 1] & 0xFF);
            int l = ((payload[pos + 2] & 0xFF) << 8) | (payload[pos + 3] & 0xFF);
            pos += 4;
            if (l < 0 || pos + l > payload.length) break;
            pos += l;
        }
    }

    private void verifyTrailingChecksum(BinaryReader reader, FormatHeader header,
                                        Map<Integer, byte[]> payloads) throws BinaryParseException {
        if (!reader.hasRemaining(4)) return;
        int expected = reader.readUInt32AsInt();
        int computed = checksumVerifier.crc32Payloads(payloads.values());
        if (expected != 0 && expected != computed) {
            throw new BinaryParseException("payload checksum mismatch");
        }
    }

    private BinaryPrescriptionPackageDocument assembleDocument(FormatHeader header, List<BinaryPrescriptionPackageSection> sections,
            Map<Integer, byte[]> payloads) {
        return new BinaryPrescriptionPackageDocument(header, List.copyOf(sections), Map.copyOf(payloads));
    }

    /** Round-trip helper for differential testing. */
    public byte[] parseAndSerialize(byte[] data) throws BinaryParseException {
        BinaryPrescriptionPackageDocument doc = parse(data);
        return new BinaryPrescriptionPackageSerializer().serialize(doc);
    }
    private void auxiliaryDecodePass1(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 0) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass2(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 1) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass3(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 2) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass4(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 3) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass5(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 4) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass6(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 0) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass7(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 1) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass8(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 2) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass9(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 3) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass10(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 4) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }

    private void auxiliaryDecodePass11(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 0) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }
    private void auxiliaryDecodePass12(BinaryPrescriptionPackageSection section, byte[] payload) throws BinaryParseException {
        if (payload == null || payload.length == 0) return;
        scanExtensionBlocks(payload, 3);
        if (section.type() == 5 + 1) {
            BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
            if (r.hasRemaining(2)) {
                int count = r.readUInt16();
                for (int j = 0; j < count && r.hasRemaining(1); j++) {
                    int l = r.readUInt8();
                    if (l > r.buffer().remaining()) break;
                    r.readBytes(l);
                }
            }
        }
    }
    private void scanExtensionBlocks(byte[] payload, int maxDepth) throws BinaryParseException {
        if (payload.length < 4 || maxDepth <= 0) return;
        BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(java.nio.ByteOrder.LITTLE_ENDIAN));
        while (r.hasRemaining(4)) {
            int tag = r.readUInt16();
            int len = r.readUInt16();
            if (len > r.buffer().remaining()) break;
            byte[] inner = r.readBytes(len);
            if ((tag & 0x8000) != 0) scanExtensionBlocks(inner, maxDepth - 1);
        }
    }

}
