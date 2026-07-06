package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Applies ESHT (clinical sheet delta) patches to a fixed grid window.
 */
public final class ClinicalSheetDeltaCodec {

    private static final byte[] MAGIC = {'E', 'S', 'H', 'T'};
    private static final int WINDOW = 768;

    public byte[] apply(byte[] input) throws BinaryParseException {
        if (input == null || input.length < 8) {
            throw new BinaryParseException("sheet delta too short");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (input[i] != MAGIC[i]) {
                throw new BinaryParseException("not ESHT");
            }
        }
        CodecRunAccumulator acc = new CodecRunAccumulator(WINDOW);
        ByteBuffer buf = ByteBuffer.wrap(input).order(ByteOrder.BIG_ENDIAN);
        buf.position(8);
        while (buf.remaining() >= 6) {
            int seg = buf.get() & 0xFF;
            int dst = buf.getShort() & 0xFFFF;
            int src = buf.getShort() & 0xFFFF;
            int len = buf.get() & 0xFF;
            if (seg == 0x10) {
                byte[] win = acc.window();
                acc.blit(win, src, dst, len + 1);
            } else if (seg == 0x11 && buf.remaining() >= len) {
                byte[] literal = new byte[len];
                buf.get(literal);
                acc.blit(literal, 0, dst, len);
            }
        }
        byte[] out = new byte[acc.cursor()];
        System.arraycopy(acc.window(), 0, out, 0, out.length);
        return out;
    }
}
