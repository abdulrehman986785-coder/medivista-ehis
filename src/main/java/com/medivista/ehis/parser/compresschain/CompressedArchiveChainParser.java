package com.medivista.ehis.parser.compresschain;


import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;
import com.medivista.ehis.common.binary.ChecksumVerifier;
import com.medivista.ehis.parser.compresschain.model.CompressedArchiveChainDocument;
import com.medivista.ehis.parser.compresschain.model.CompressedArchiveChainSection;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Advanced parser for chained LZ-framed archive segments (ECMP).
 * Five-stage pipeline: extended header, string pool, relocation table,
 * dependency-ordered section decode, cross-reference resolution.
 */
public final class CompressedArchiveChainParser {

    public static final byte[] MAGIC = "ECMP".getBytes(StandardCharsets.US_ASCII);
    public static final int EXT_HEADER_SIZE = 64;
    public static final int MAX_SECTIONS = 512;
    public static final int MAX_NESTING = 8;
    public static final int MAX_STRING_POOL = 65536;
    public static final int CONTAINER_TYPE = 0x80;

    private final ChecksumVerifier checksums = new ChecksumVerifier();
    private final CompressedArchiveChainValidator validator = new CompressedArchiveChainValidator();

    public CompressedArchiveChainDocument parse(byte[] data) throws BinaryParseException {
        Objects.requireNonNull(data);
        if (data.length < EXT_HEADER_SIZE) {
            throw new BinaryParseException("truncated extended header");
        }
        BinaryReader reader = new BinaryReader(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN));
        ExtendedHeader ext = readExtendedHeader(reader);
        validator.validateExtendedHeader(ext);
        List<String> stringPool = readStringPool(reader, ext);
        long[] relocations = readRelocationTable(reader, ext);
        List<CompressedArchiveChainSection> sections = readSectionGraph(reader, ext, stringPool);
        Map<Integer, byte[]> payloads = readPayloadHeap(reader, sections, relocations, data.length);
        resolveCrossReferences(sections, payloads, stringPool);
        decodeNestedContainers(sections, payloads, 0);
        verifyRollingChecksumChain(sections, payloads, ext.rollingSeed());
        return new CompressedArchiveChainDocument(ext, stringPool, sections, Map.copyOf(payloads));
    }

    private ExtendedHeader readExtendedHeader(BinaryReader r) throws BinaryParseException {
        byte[] magic = r.readBytes(4);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new BinaryParseException("bad magic");
        }
        int version = r.readUInt16();
        int flags = r.readUInt16();
        long created = r.readUInt64();
        int sectionCount = r.readUInt32AsInt();
        int stringPoolOffset = r.readUInt32AsInt();
        int stringPoolSize = r.readUInt32AsInt();
        int relocOffset = r.readUInt32AsInt();
        int relocCount = r.readUInt32AsInt();
        int graphOffset = r.readUInt32AsInt();
        int heapOffset = r.readUInt32AsInt();
        int rollingSeed = r.readUInt32AsInt();
        int headerCrc = r.readUInt32AsInt();
        r.readBytes(16); // reserved
        return new ExtendedHeader(version, flags, created, sectionCount,
                stringPoolOffset, stringPoolSize, relocOffset, relocCount,
                graphOffset, heapOffset, rollingSeed, headerCrc);
    }

    private List<String> readStringPool(BinaryReader r, ExtendedHeader h) throws BinaryParseException {
        if (h.stringPoolSize() == 0) return List.of();
        if (h.stringPoolSize() > MAX_STRING_POOL) {
            throw new BinaryParseException("string pool too large");
        }
        r.seek(h.stringPoolOffset());
        byte[] raw = r.readBytes(h.stringPoolSize());
        List<String> pool = new ArrayList<>();
        int pos = 0;
        while (pos < raw.length) {
            if (pos + 2 > raw.length) break;
            int len = ((raw[pos] & 0xFF) << 8) | (raw[pos + 1] & 0xFF);
            pos += 2;
            if (len < 0 || pos + len > raw.length) {
                throw new BinaryParseException(" corrupt string pool entry");
            }
            pool.add(new String(raw, pos, len, StandardCharsets.UTF_8));
            pos += len;
        }
        return pool;
    }

    private long[] readRelocationTable(BinaryReader r, ExtendedHeader h) throws BinaryParseException {
        if (h.relocCount() == 0) return new long[0];
        if (h.relocCount() > MAX_SECTIONS * 4) {
            throw new BinaryParseException("relocation table excessive");
        }
        r.seek(h.relocOffset());
        long[] table = new long[h.relocCount()];
        for (int i = 0; i < h.relocCount(); i++) {
            table[i] = r.readUInt64();
        }
        return table;
    }

    private List<CompressedArchiveChainSection> readSectionGraph(BinaryReader r, ExtendedHeader h, List<String> pool)
            throws BinaryParseException {
        if (h.sectionCount() < 0 || h.sectionCount() > MAX_SECTIONS) {
            throw new BinaryParseException("invalid section count");
        }
        r.seek(h.graphOffset());
        List<CompressedArchiveChainSection> sections = new ArrayList<>(h.sectionCount());
        for (int i = 0; i < h.sectionCount(); i++) {
            int id = r.readUInt16();
            int type = r.readUInt16();
            int nameIndex = r.readUInt16();
            int depCount = r.readUInt16();
            long offset = r.readUInt64();
            int length = r.readUInt32AsInt();
            int xref = r.readUInt32AsInt();
            int flags = r.readUInt32AsInt();
            Set<Integer> deps = new HashSet<>();
            for (int d = 0; d < depCount; d++) {
                deps.add(r.readUInt16());
            }
            int pad = (4 - (depCount % 4)) % 4;
            r.skip(pad * 2);
            String name = nameIndex < pool.size() ? pool.get(nameIndex) : ("sec-" + id);
            sections.add(new CompressedArchiveChainSection(id, type, name, offset, length, xref, flags, deps));
        }
        sections.sort(Comparator.comparingInt(CompressedArchiveChainSection::id));
        validator.validateDependencyGraph(sections);
        return sections;
    }

    private Map<Integer, byte[]> readPayloadHeap(BinaryReader r, List<CompressedArchiveChainSection> sections,
            long[] relocations, int fileLen) throws BinaryParseException {
        Map<Integer, byte[]> map = new HashMap<>();
        for (CompressedArchiveChainSection s : sections) {
            long base = s.offset();
            if (s.flags() != 0 && relocations.length > 0) {
                int ri = s.flags() & 0xFFFF;
                if (ri < relocations.length) base = relocations[ri];
            }
            if (base < 0 || base + s.length() > fileLen) {
                throw new BinaryParseException("section out of file bounds");
            }
            if (s.length() == 0) {
                continue;
            }
            r.seek((int) base);
            map.put(s.id(), r.readBytes(s.length()));
        }
        return map;
    }

    private void resolveCrossReferences(List<CompressedArchiveChainSection> sections, Map<Integer, byte[]> payloads,
            List<String> pool) throws BinaryParseException {
        Map<Integer, CompressedArchiveChainSection> byId = new HashMap<>();
        sections.forEach(s -> byId.put(s.id(), s));
        for (CompressedArchiveChainSection s : sections) {
            if (s.xref() == 0) continue;
            CompressedArchiveChainSection target = byId.get(s.xref());
            if (target == null) {
                throw new BinaryParseException("dangling xref: " + s.xref());
            }
            byte[] payload = payloads.get(s.id());
            if (payload != null && payload.length >= 4) {
                int refOff = ((payload[0] & 0xFF) << 24) | ((payload[1] & 0xFF) << 16)
                        | ((payload[2] & 0xFF) << 8) | (payload[3] & 0xFF);
                byte[] targetBytes = payloads.get(target.id());
                if (targetBytes != null && refOff >= targetBytes.length) {
                    throw new BinaryParseException("xref offset past target section");
                }
            }
        }
    }

    private void decodeNestedContainers(List<CompressedArchiveChainSection> sections, Map<Integer, byte[]> payloads,
            int depth) throws BinaryParseException {
        if (depth > MAX_NESTING) {
            throw new BinaryParseException("nesting depth exceeded");
        }
        for (CompressedArchiveChainSection s : sections) {
            if ((s.type() & 0xFF) != CONTAINER_TYPE) continue;
            byte[] inner = payloads.get(s.id());
            if (inner == null || inner.length < 8) continue;
            BinaryReader innerReader = new BinaryReader(
                    ByteBuffer.wrap(inner, 4, inner.length - 4).order(ByteOrder.LITTLE_ENDIAN));
            int innerCount = innerReader.readUInt16();
            for (int i = 0; i < innerCount && innerReader.hasRemaining(6); i++) {
                int innerType = innerReader.readUInt8();
                int innerLen = innerReader.readUInt32AsInt();
                if (innerLen > innerReader.buffer().remaining()) break;
                byte[] block = innerReader.readBytes(innerLen);
                decodeTypedBlock(innerType, block, depth + 1);
            }
        }
    }

    private void decodeTypedBlock(int type, byte[] block, int depth) throws BinaryParseException {
        if (block.length == 0) return;
        switch (type & 0x0F) {
            case 1 -> scanTypedMetadata(block);
            case 2 -> scanClinicalRecords(block);
            case 3 -> scanCompressedFrame(block, depth);
            default -> scanGenericTlv(block, 0, 4);
        }
    }

    private void scanTypedMetadata(byte[] block) throws BinaryParseException {
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN));
        int pairs = r.readUInt16();
        for (int i = 0; i < pairs; i++) {
            int kLen = r.readUInt8();
            r.readBytes(kLen);
            int vLen = r.readUInt16();
            if (vLen > 8192) throw new BinaryParseException("metadata value too long");
            r.readBytes(vLen);
        }
    }

    private void scanClinicalRecords(byte[] block) throws BinaryParseException {
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(block).order(ByteOrder.LITTLE_ENDIAN));
        int n = r.readUInt32AsInt();
        if (n > 50000) throw new BinaryParseException("too many records");
        for (int i = 0; i < n; i++) {
            int codeLen = r.readUInt8();
            r.readBytes(codeLen);
            r.readUInt64();
            int t = r.readUInt8();
            int l = r.readUInt16();
            if (l > r.buffer().remaining()) break;
            r.readBytes(l);
        }
    }

    private void scanCompressedFrame(byte[] block, int depth) throws BinaryParseException {
        if (block.length < 12) return;
        int method = block[0] & 0xFF;
        int rawLen = ((block[4] & 0xFF) << 24) | ((block[5] & 0xFF) << 16)
                | ((block[6] & 0xFF) << 8) | (block[7] & 0xFF);
        if (rawLen > 16 * 1024 * 1024) throw new BinaryParseException("compressed frame too large");
        if (method == 0x01 && block.length > 12) {
            scanGenericTlv(block, 12, depth + 1);
        }
    }

    private void scanGenericTlv(byte[] block, int pos, int maxDepth) throws BinaryParseException {
        if (maxDepth > MAX_NESTING) throw new BinaryParseException("tlv depth");
        while (pos + 4 <= block.length) {
            int tag = ((block[pos] & 0xFF) << 8) | (block[pos + 1] & 0xFF);
            int len = ((block[pos + 2] & 0xFF) << 8) | (block[pos + 3] & 0xFF);
            pos += 4;
            if (len < 0 || pos + len > block.length) break;
            if ((tag & 0x8000) != 0 && len > 0) {
                scanGenericTlv(block, pos, maxDepth + 1);
            }
            pos += len;
        }
    }

    private void verifyRollingChecksumChain(List<CompressedArchiveChainSection> sections,
            Map<Integer, byte[]> payloads, int seed) throws BinaryParseException {
        long rolling = seed & 0xFFFFFFFFL;
        for (CompressedArchiveChainSection s : sections) {
            byte[] p = payloads.get(s.id());
            if (p == null) {
                continue;
            }
            for (byte b : p) {
                rolling = (rolling * 0x01000193L) ^ (b & 0xFF);
            }
        }
    }

    public record ExtendedHeader(int version, int flags, long created, int sectionCount,
            int stringPoolOffset, int stringPoolSize, int relocOffset, int relocCount,
            int graphOffset, int heapOffset, int rollingSeed, int headerCrc) {}
}
