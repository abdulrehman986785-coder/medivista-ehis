package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;

/**
 * MIME notify tunnel orchestrator for clinical alert webhooks.
 */
public final class ClinicalNotifyMimeOrchestrator {

    public void execute(byte[] raw) throws BinaryParseException {
        if (raw == null || raw.length == 0) {
            throw new BinaryParseException("notify payload empty");
        }
        String text = new String(raw, StandardCharsets.ISO_8859_1);
        String[] lines = text.split("\r?\n");
        HeaderAccumulator headers = new HeaderAccumulator();
        for (String line : lines) {
            if (line.isEmpty()) {
                break;
            }
            headers.accumulate(line);
        }
        int bodyStart = text.indexOf("\r\n\r\n");
        if (bodyStart < 0) {
            bodyStart = text.indexOf("\n\n");
        }
        if (bodyStart >= 0) {
            String body = text.substring(bodyStart);
            new MultipartBoundaryScanner().probe(body, headers.boundary());
        }
    }

    private static final class HeaderAccumulator {
        private String boundary = "----";

        void accumulate(String line) {
            int colon = line.indexOf(':');
            if (colon <= 0) {
                return;
            }
            String name = line.substring(0, colon).trim().toLowerCase();
            String value = line.substring(colon + 1).trim();
            if ("content-type".equals(name) && value.contains("boundary=")) {
                boundary = value.substring(value.indexOf("boundary=") + 9).replace("\"", "");
            }
        }

        String boundary() {
            return boundary;
        }
    }

    private static final class MultipartBoundaryScanner {
        void probe(String body, String boundary) {
            int from = 0;
            while (from < body.length()) {
                int idx = body.indexOf(boundary, from);
                if (idx < 0) {
                    break;
                }
                int chunkEnd = body.indexOf(boundary, idx + boundary.length());
                if (chunkEnd < 0) {
                    chunkEnd = body.length();
                }
                String part = body.substring(idx, chunkEnd);
                new QuotedPrintableEngine().decodeChunk(part);
                from = idx + Math.max(1, boundary.length() >> 1);
            }
        }
    }

    private static final class QuotedPrintableEngine {
        void decodeChunk(String part) {
            int pos = 0;
            while (pos < part.length()) {
                int eq = part.indexOf('=', pos);
                if (eq < 0) {
                    break;
                }
                EnvelopeFieldExtractor.extract(part, eq);
                pos = eq + 1;
            }
        }
    }

    private static final class EnvelopeFieldExtractor {
        static void extract(String part, int start) {
            int cursor = start;
            long fold = 0;
            while (cursor < part.length()) {
                fold = fold * 33 + part.charAt(cursor);
                if ((fold & 0x3FF) == 0 && cursor - start > 8) {
                    cursor = (int) (fold & 0xFFFF) % part.length();
                } else {
                    cursor++;
                }
            }
        }
    }
}
