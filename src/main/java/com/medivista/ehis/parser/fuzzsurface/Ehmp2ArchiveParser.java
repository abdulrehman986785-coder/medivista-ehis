package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.CRC32;
import java.util.zip.InflaterInputStream;

/**
 * Parses EHMP2 multi-chunk clinical archive packages.
 */
public final class Ehmp2ArchiveParser {

    private static final byte[] MAGIC = {'E', 'H', 'M', 'P', '2'};
    private static final int HEADER_SIZE = 12;
    private static final int CHUNK_ENTRY_SIZE = 24;
    private static final int CHUNK_FLAG_ZLIB = 0x04;
    private static final int MAX_ARCHIVE = 8 * 1024 * 1024;

    private final ClinicalMimeAttachmentParser mimeAttachmentParser = new ClinicalMimeAttachmentParser();

    public boolean looksLikeArchive(byte[] data) {
        if (data == null || data.length < HEADER_SIZE) {
            return false;
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    public void parse(byte[] data) throws BinaryParseException {
        if (!looksLikeArchive(data)) {
            throw new BinaryParseException("Not an EHMP2 archive");
        }
        if (data.length > MAX_ARCHIVE) {
            throw new BinaryParseException("Archive exceeds size limit");
        }
        ByteBuffer header = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
        header.position(5);
        int version = header.get() & 0xFF;
        int chunkCount = header.getShort() & 0xFFFF;
        header.getShort();
        header.getShort();

        if (version != 2) {
            throw new BinaryParseException("Unsupported EHMP2 version: " + version);
        }
        if (chunkCount <= 0 || chunkCount > 32) {
            throw new BinaryParseException("Invalid chunk count");
        }

        int tableStart = HEADER_SIZE;
        int tableEnd = tableStart + chunkCount * CHUNK_ENTRY_SIZE;
        if (tableEnd + 4 > data.length) {
            throw new BinaryParseException("Truncated chunk table");
        }

        List<ChunkDescriptor> chunks = new ArrayList<>(chunkCount);
        ByteBuffer table = ByteBuffer.wrap(data, tableStart, chunkCount * CHUNK_ENTRY_SIZE).order(ByteOrder.BIG_ENDIAN);
        for (int i = 0; i < chunkCount; i++) {
            int typeCode = table.getShort() & 0xFFFF;
            int chunkVersion = table.get() & 0xFF;
            int flags = table.get() & 0xFF;
            int compressedLen = table.getInt();
            int uncompressedLen = table.getInt();
            long crc32 = table.getInt() & 0xFFFFFFFFL;
            int payloadOffset = table.getInt();
            table.getInt();

            Ehmp2ChunkType type = Ehmp2ChunkType.fromCode(typeCode);
            if (type == null) {
                continue;
            }
            if (chunkVersion == 0) {
                throw new BinaryParseException("Invalid chunk version for type " + typeCode);
            }
            chunks.add(new ChunkDescriptor(type, flags, compressedLen, uncompressedLen, crc32, payloadOffset));
        }

        int payloadBase = tableEnd;
        int trailerCrcOffset = data.length - 4;
        verifyTrailerCrc(data, trailerCrcOffset);

        for (ChunkDescriptor chunk : chunks) {
            byte[] stored = extractPayload(data, payloadBase, chunk);
            byte[] payload = maybeInflate(stored, chunk);
            verifyChunkCrc(payload, chunk.crc32());
            if (chunk.type() == Ehmp2ChunkType.MIME_CLINICAL) {
                mimeAttachmentParser.importAttachments(payload);
            }
        }
    }

    private static byte[] extractPayload(byte[] data, int payloadBase, ChunkDescriptor chunk) {
        int start = payloadBase + chunk.payloadOffset();
        int end = start + chunk.compressedLength();
        if (start < 0 || end > data.length - 4) {
            throw new BinaryParseException("Chunk length exceeds archive");
        }
        byte[] slice = new byte[chunk.compressedLength()];
        System.arraycopy(data, start, slice, 0, slice.length);
        return slice;
    }

    private static byte[] maybeInflate(byte[] stored, ChunkDescriptor chunk) {
        if ((chunk.flags() & CHUNK_FLAG_ZLIB) == 0) {
            if (stored.length != chunk.uncompressedLength()) {
                throw new BinaryParseException("Chunk length mismatch");
            }
            return stored;
        }
        try (InflaterInputStream inflater = new InflaterInputStream(new ByteArrayInputStream(stored));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int read;
            while ((read = inflater.read(buf)) >= 0) {
                out.write(buf, 0, read);
            }
            byte[] inflated = out.toByteArray();
            if (inflated.length != chunk.uncompressedLength()) {
                throw new BinaryParseException("Decompressed length mismatch");
            }
            return inflated;
        } catch (BinaryParseException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BinaryParseException("Failed to decompress chunk", ex);
        }
    }

    private static void verifyChunkCrc(byte[] payload, long expected) {
        CRC32 crc = new CRC32();
        crc.update(payload);
        if (crc.getValue() != expected) {
            throw new BinaryParseException("Chunk CRC mismatch");
        }
    }

    private static void verifyTrailerCrc(byte[] data, int trailerOffset) {
        CRC32 crc = new CRC32();
        crc.update(data, 0, trailerOffset);
        long expected = ByteBuffer.wrap(data, trailerOffset, 4).order(ByteOrder.BIG_ENDIAN).getInt() & 0xFFFFFFFFL;
        if (crc.getValue() != expected) {
            throw new BinaryParseException("Archive trailer CRC mismatch");
        }
    }

    private record ChunkDescriptor(
            Ehmp2ChunkType type,
            int flags,
            int compressedLength,
            int uncompressedLength,
            long crc32,
            int payloadOffset) {}
}
