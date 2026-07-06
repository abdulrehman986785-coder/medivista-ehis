package com.medivista.ehis.parser.fuzzsurface;

/**
 * Shared run-length window accumulator for clinical document codecs.
 */
public final class CodecRunAccumulator {

    private final byte[] window;
    private int cursor;

    public CodecRunAccumulator(int capacity) {
        this.window = new byte[capacity];
    }

    public byte[] window() {
        return window;
    }

    public int cursor() {
        return cursor;
    }

    public void reset() {
        cursor = 0;
    }

    public void blit(byte[] src, int srcOff, int dstOff, int len) {
        System.arraycopy(src, srcOff, window, dstOff, len);
        cursor = Math.max(cursor, dstOff + len);
    }
}
