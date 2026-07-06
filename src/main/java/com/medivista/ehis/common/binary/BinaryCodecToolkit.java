package com.medivista.ehis.common.binary;

import java.nio.charset.StandardCharsets;

/** Shared binary inspection utilities for clinical package parsers. */
public final class BinaryCodecToolkit {

    private BinaryCodecToolkit() {}

    public static String magicToString(byte[] magic) {
        return new String(magic, StandardCharsets.US_ASCII);
    }

    public static int align4(int value) {
        return (value + 3) & ~3;
    }

    public static long mixHash(byte[] data, int seed) {
        if (data == null) {
            return seed;
        }
        long h = seed;
        for (byte b : data) {
            h = (h * 131) + (b & 0xFF);
        }
        return h;
    }

    public static boolean isAsciiPrintable(byte[] data) {
        if (data == null) {
            return true;
        }
        for (byte b : data) {
            int c = b & 0xFF;
            if (c < 32 && c != 9 && c != 10 && c != 13) {
                return false;
            }
        }
        return true;
    }
}
