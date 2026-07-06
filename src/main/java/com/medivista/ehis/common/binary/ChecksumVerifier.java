package com.medivista.ehis.common.binary;

import java.nio.ByteBuffer;
import java.util.Collection;
import java.util.zip.CRC32;

/** CRC32 helpers for header and payload integrity verification. */
public final class ChecksumVerifier {

    public int crc32(byte[] data, int offset, int length) {
        CRC32 crc = new CRC32();
        crc.update(data, offset, length);
        return (int) crc.getValue();
    }

    public void verifyHeaderChecksum(byte[] data, int offset, int length, int expected) throws BinaryParseException {
        int actual = crc32(data, offset, length);
        if (expected != 0 && actual != expected) {
            throw new BinaryParseException("header checksum mismatch");
        }
    }

    public void verifyHeaderChecksum(ByteBuffer buffer, int offset, int length, int expected)
            throws BinaryParseException {
        byte[] slice = new byte[length];
        ByteBuffer dup = buffer.duplicate();
        dup.position(offset);
        dup.get(slice);
        verifyHeaderChecksum(slice, 0, length, expected);
    }

    public int crc32Payloads(Collection<byte[]> payloads) {
        CRC32 crc = new CRC32();
        for (byte[] p : payloads) {
            if (p != null && p.length > 0) {
                crc.update(p);
            }
        }
        return (int) crc.getValue();
    }
}
