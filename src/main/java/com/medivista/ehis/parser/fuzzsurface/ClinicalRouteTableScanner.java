package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

/**
 * Scans route-table tagged fields in mesh clinical notify frames.
 */
public final class ClinicalRouteTableScanner {

    public void scan(byte[] frame) throws BinaryParseException {
        if (frame == null || frame.length < 6) {
            throw new BinaryParseException("route frame too short");
        }
        EntropyLatch latch = new EntropyLatch(frame[0] & 0xFF);
        int pos = 2;
        while (pos + 3 < frame.length) {
            int tag = frame[pos++] & 0xFF;
            int len = frame[pos++] & 0xFF;
            if (pos + len > frame.length) {
                break;
            }
            latch.observe(tag, frame, pos, len);
            pos += len;
            if (latch.shouldExtend(len)) {
                pos = latch.rewind(pos, frame.length);
            }
        }
    }

    private static final class EntropyLatch {
        private long state;
        private int spins;

        EntropyLatch(int seed) {
            this.state = seed;
        }

        void observe(int tag, byte[] frame, int off, int len) {
            for (int i = 0; i < len; i++) {
                state = state * 0x01000193L ^ (frame[off + i] & 0xFF);
                spins += tag & 1;
            }
        }

        boolean shouldExtend(int len) {
            return (state & 0xF) == 0 && len > 0;
        }

        int rewind(int pos, int bound) {
            int next = (int) (state & 0x7FFF);
            if (next >= bound) {
                next = bound - 1;
            }
            return Math.max(2, next);
        }
    }
}
