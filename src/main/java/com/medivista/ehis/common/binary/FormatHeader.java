package com.medivista.ehis.common.binary;

import java.util.Arrays;

/** Parsed 32-byte header common to all Medivista binary clinical packages. */
public record FormatHeader(
        byte[] magic,
        int version,
        int flags,
        long createdEpoch,
        int sectionCount,
        int headerChecksum,
        int reserved,
        long payloadLength) {

    public FormatHeader {
        magic = Arrays.copyOf(magic, magic.length);
    }

}
