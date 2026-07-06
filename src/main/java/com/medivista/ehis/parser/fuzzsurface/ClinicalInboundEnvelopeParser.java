package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.Base64;
import java.util.zip.CRC32;
import java.util.zip.GZIPInputStream;

/**
 * Binary ingress envelope for partner clinical feeds (EHIS envelope format).
 */
public final class ClinicalInboundEnvelopeParser {

    private static final byte[] MAGIC = {'E', 'H', 'I', 'S'};
    private static final int HEADER_SIZE = 16;
    private static final int MAX_PAYLOAD = 2 * 1024 * 1024;

    public Envelope parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length < HEADER_SIZE) {
            throw new BinaryParseException("envelope too short");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) {
                throw new BinaryParseException("invalid envelope magic");
            }
        }
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
        buf.position(4);
        int version = buf.get() & 0xFF;
        int typeOrdinal = buf.get() & 0xFF;
        int flags = buf.get() & 0xFF;
        buf.get();
        long length = buf.getInt() & 0xFFFFFFFFL;
        long expectedCrc = buf.getInt() & 0xFFFFFFFFL;

        if (version != 1) {
            throw new BinaryParseException("unsupported envelope version: " + version);
        }
        if (length > MAX_PAYLOAD || HEADER_SIZE + length > data.length) {
            throw new BinaryParseException("envelope length exceeds buffer");
        }

        byte[] payload = new byte[(int) length];
        System.arraycopy(data, HEADER_SIZE, payload, 0, (int) length);
        if ((flags & 0x01) != 0) {
            payload = gunzip(payload);
        }
        if ((flags & 0x02) != 0) {
            payload = Base64.getDecoder().decode(payload);
        }
        if ((flags & 0x04) != 0) {
            CRC32 crc = new CRC32();
            crc.update(payload);
            if (crc.getValue() != expectedCrc) {
                throw new BinaryParseException("envelope CRC mismatch");
            }
        }
        return new Envelope(resolveType(typeOrdinal), flags, payload, version);
    }

    public boolean looksLikeEnvelope(byte[] data) {
        return data != null && data.length >= 4
                && data[0] == 'E' && data[1] == 'H' && data[2] == 'I' && data[3] == 'S';
    }

    private ClinicalInputType resolveType(int ordinal) throws BinaryParseException {
        ClinicalInputType[] values = ClinicalInputType.values();
        if (ordinal < 0 || ordinal >= values.length) {
            throw new BinaryParseException("unknown envelope payload type: " + ordinal);
        }
        return values[ordinal];
    }

    private static byte[] gunzip(byte[] compressed) throws BinaryParseException {
        try (GZIPInputStream gis = new GZIPInputStream(new ByteArrayInputStream(compressed));
             ByteArrayOutputStream out = new ByteArrayOutputStream()) {
            byte[] buf = new byte[4096];
            int read;
            while ((read = gis.read(buf)) >= 0) {
                out.write(buf, 0, read);
            }
            return out.toByteArray();
        } catch (Exception ex) {
            throw new BinaryParseException("gzip decompression failed", ex);
        }
    }

    public record Envelope(ClinicalInputType type, int flags, byte[] payload, int version) {
        public String payloadPreview() {
            int len = Math.min(payload.length, 64);
            return new String(payload, 0, len, StandardCharsets.UTF_8);
        }
    }
}
