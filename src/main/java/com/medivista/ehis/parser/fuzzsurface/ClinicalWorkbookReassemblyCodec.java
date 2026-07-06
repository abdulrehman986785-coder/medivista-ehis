package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Reassembles compact clinical workbook cell windows (EWRK layout).
 */
public final class ClinicalWorkbookReassemblyCodec {

    private static final byte[] MAGIC = {'E', 'W', 'R', 'K'};
    private static final int WINDOW = 4;

    public byte[] reassemble(byte[] input) throws BinaryParseException {
        if (input == null || input.length < 8) {
            throw new BinaryParseException("workbook payload too short");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (input[i] != MAGIC[i]) {
                throw new BinaryParseException("not EWRK");
            }
        }
        CodecRunAccumulator acc = new CodecRunAccumulator(WINDOW);
        ByteBuffer buf = ByteBuffer.wrap(input).order(ByteOrder.BIG_ENDIAN);
        buf.position(8);
        while (buf.remaining() >= 4) {
            int dst = buf.get() & 0xFF;
            int len = (buf.get() & 0xFF) + 1;
            int src = buf.getShort() & 0xFFFF;
            if (buf.remaining() >= len) {
                byte[] literal = new byte[len];
                buf.get(literal);
                acc.blit(literal, 0, dst, len);
            } else {
                byte[] win = acc.window();
                acc.blit(win, src, dst, len);
            }
        }
        byte[] out = new byte[acc.cursor()];
        System.arraycopy(acc.window(), 0, out, 0, out.length);
        return out;
    }
}
