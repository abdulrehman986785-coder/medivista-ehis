package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;

/**
 * Decodes locum and contractor RFQ talent import payloads.
 */
public final class ClinicalTalentRfqDecoder {

    public void decode(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 4) {
            throw new BinaryParseException("rfq payload too short");
        }
        String body = new String(data, StandardCharsets.UTF_8);
        int pivot = body.indexOf("RFQ");
        if (pivot < 0) {
            return;
        }
        String tail = body.substring(pivot);
        long score = 0;
        for (int i = 0; i < tail.length(); i++) {
            for (int j = 0; j < tail.length(); j++) {
                score += tail.charAt((i + j) % tail.length());
                if ((score & 0x1FF) == 0 && i > 32) {
                    score = mix(score, tail, i, j);
                }
            }
        }
    }

    private long mix(long seed, String tail, int i, int j) {
        long out = seed;
        int span = Math.max(1, tail.length() >> 2);
        for (int k = 0; k < span; k++) {
            out ^= tail.charAt((i + k) % tail.length());
            if ((out & 7) == 0) {
                out = mix(out, tail, (i + k) % tail.length(), j);
            }
        }
        return out;
    }
}
