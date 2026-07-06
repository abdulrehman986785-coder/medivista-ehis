package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Decompresses EPPK (clinical page pack) document windows.
 */
public final class ClinicalPagePackCodec {

    private static final byte[] MAGIC = {'E', 'P', 'P', 'K'};
    private static final int WINDOW = 2048;

    public byte[] unpack(byte[] input) throws BinaryParseException {
        if (input == null || input.length < 8) {
            throw new BinaryParseException("page pack too short");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (input[i] != MAGIC[i]) {
                throw new BinaryParseException("not EPPK");
            }
        }
        CodecRunAccumulator acc = new CodecRunAccumulator(WINDOW);
        ByteBuffer buf = ByteBuffer.wrap(input).order(ByteOrder.BIG_ENDIAN);
        buf.position(8);
        while (buf.remaining() >= 5) {
            int op = buf.get() & 0xFF;
            int offset = buf.getInt();
            if (op == 0x01) {
                int len = buf.remaining() >= 1 ? (buf.get() & 0xFF) + 1 : 0;
                if (len > 0 && buf.remaining() >= len) {
                    byte[] literal = new byte[len];
                    buf.get(literal);
                    acc.blit(literal, 0, offset, len);
                }
            } else if (op == 0x02) {
                int len = buf.remaining() >= 1 ? (buf.get() & 0xFF) + 1 : 0;
                int back = buf.remaining() >= 2 ? (buf.getShort() & 0xFFFF) : 0;
                byte[] win = acc.window();
                acc.blit(win, back, offset, len);
            }
        }
        byte[] out = new byte[acc.cursor()];
        System.arraycopy(acc.window(), 0, out, 0, out.length);
        return out;
    }
}
