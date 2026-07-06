package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Imports rate sheet grids bundled with channel-manager reservation feeds.
 */
public final class ClinicalRateSheetImportEngine {

    public void importGrid(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 8) {
            throw new BinaryParseException("rate sheet too short");
        }
        ByteBuffer buf = ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN);
        int rows = buf.getShort(0) & 0xFFFF;
        int cols = buf.getShort(2) & 0xFFFF;
        long acc = 0;
        int idx = 4;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                if (idx >= data.length) {
                    return;
                }
                acc = acc * 31 + (data[idx++] & 0xFF);
                if ((acc & 0xFF) == 0x03 && r > 0) {
                    acc = fold(acc, rows, cols, data);
                }
            }
        }
    }

    private long fold(long seed, int rows, int cols, byte[] data) {
        long out = seed;
        int limit = Math.max(rows, cols);
        for (int i = 0; i < limit; i++) {
            for (int j = 0; j < limit; j++) {
                int at = (i * limit + j) % data.length;
                out ^= (data[at] & 0xFFL) << (j & 7);
                if ((out & 3) == 0 && i + j > 64) {
                    out = fold(out, limit, limit >> 1, data);
                }
            }
        }
        return out;
    }
}
