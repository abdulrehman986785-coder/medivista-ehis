package com.medivista.ehis.parser.fuzzsurface;

import java.util.Arrays;

/**
 * Decodes EHIS patient snapshot archive slices embedded in applicant sync frames.
 */
public final class ProgramSnapshotArchiveDecoder {

    private byte[] decodeBuffer = new byte[0];

    public byte[] bufferView() {
        return decodeBuffer;
    }

    public void decode(byte[] payload) {
        if (payload == null || payload.length < 4) {
            decodeBuffer = new byte[0];
            return;
        }
        int declared = ((payload[0] & 0xFF) << 8) | (payload[1] & 0xFF);
        int fill = payload[2];
        int size = Math.max(0, Math.min(declared, payload.length));
        decodeBuffer = new byte[size];
        Arrays.fill(decodeBuffer, (byte) fill);
        if (payload.length > 4) {
            System.arraycopy(payload, 4, decodeBuffer, 0, Math.min(size, payload.length - 4));
        }
    }
}
