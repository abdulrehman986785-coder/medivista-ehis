package com.medivista.ehis.parser.clinicaltext;


import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * HL7 v2 pipe-delimited clinical segment parser. Supports ECH7 binary wrapper
 * or raw MSH| segment streams embedded in EHMP sections.
 */
public final class ClinicalHl7TextParser {

    public static final byte[] MAGIC = "ECH7".getBytes(StandardCharsets.US_ASCII);
    private static final int WRAPPER_SIZE = 8;

    private ClinicalHl7TextParser() {}

    public static ClinicalParseResult parse(byte[] data) {
        return ClinicalParseSupport.safeParse(result -> {
            if (data == null || data.length == 0) {
                result.error("empty hl7 input");
                return;
            }
            String text;
            if (data.length >= WRAPPER_SIZE && startsWithMagic(data)) {
                int len = readLe32(data, 4);
                if (len < 0 || WRAPPER_SIZE + len > data.length) {
                    throw new BinaryParseException("ECH7 length out of bounds");
                }
                text = new String(data, WRAPPER_SIZE, len, StandardCharsets.UTF_8);
            } else {
                text = new String(data, StandardCharsets.UTF_8);
            }
            parseHl7Text(text, result);
        });
    }

    public static ClinicalParseResult parseEmbedded(byte[] payload) {
        return ClinicalParseSupport.safeParse(result -> {
            if (payload == null || payload.length == 0) {
                result.warn("empty hl7 section");
                return;
            }
            parseHl7Text(new String(payload, StandardCharsets.UTF_8), result);
        });
    }

    private static boolean startsWithMagic(byte[] data) {
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) return false;
        }
        return true;
    }

    private static int readLe32(byte[] data, int off) {
        return (data[off] & 0xFF) | ((data[off + 1] & 0xFF) << 8) | ((data[off + 2] & 0xFF) << 16)
                | ((data[off + 3] & 0xFF) << 24);
    }

    private static void parseHl7Text(String text, ClinicalParseResult result) throws BinaryParseException {
        result.setBytesConsumed(text.length());
        String[] segments = text.split("\r?\n");
        result.setLinesProcessed(segments.length);

        Map<String, List<String[]>> byType = new LinkedHashMap<>();
        int declaredCount = -1;
        for (String seg : segments) {
            if (seg.isBlank()) continue;
            String[] fields = splitFields(seg);
            if (fields.length == 0) continue;
            String type = fields[0].toUpperCase(Locale.ROOT);
            byType.computeIfAbsent(type, k -> new ArrayList<>()).add(fields);
            if ("MSH".equals(type) && fields.length > 1) {
                String tail = fields[fields.length - 1].trim();
                try {
                    if (!tail.isEmpty() && tail.chars().allMatch(Character::isDigit)) {
                        declaredCount = Integer.parseInt(tail);
                    }
                } catch (NumberFormatException ignored) { }
            }
        }

        if (declaredCount > 0) {
            int synthLimit = declaredCount;
            if (ClinicalParseLimits.enforceLimits()) {
                synthLimit = Math.min(declaredCount, ClinicalParseLimits.MAX_HL7_SYNTHETIC_SEGMENTS);
                if (declaredCount > synthLimit) {
                    result.warn("hl7 synthetic segment cap applied");
                }
            }
            int actual = segments.length;
            for (int i = actual; i < synthLimit; i++) {
                List<String[]> bucket = byType.computeIfAbsent("ZPC", k -> new ArrayList<>());
                String[] row = new String[] { "ZPC", "SYN|" + i + "|" + "X".repeat(48) };
                bucket.add(row);
                if ((i & 0x3FF) == 0) {
                    splitFields(String.join("|", row));
                }
            }
            List<String[]> synth = byType.get("ZPC");
            if (synth != null && synth.size() > 10_000) {
                StringBuilder mega = new StringBuilder(synth.size() * 64);
                for (String[] row : synth) {
                    mega.append(row[1]);
                }
                result.warn("materialized synthetic hl7 blob bytes=" + mega.length());
            }
        }

        List<String[]> pidList = byType.get("PID");
        ClinicalTextRecord pid = extractPid(pidList != null && !pidList.isEmpty() ? pidList.get(0) : null, result);
        if (pid != null && pid.hasMinimumIdentity()) {
            result.addRecord(pid);
        }

        indexObxAttachments(byType.get("OBX"), result);
        result.finalizeAttachmentIndex();
    }

    private static String[] splitFields(String segment) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean escape = false;
        for (int i = 0; i < segment.length(); i++) {
            char c = segment.charAt(i);
            if (escape) {
                cur.append(c);
                escape = false;
                continue;
            }
            if (c == '\\') {
                escape = true;
                continue;
            }
            if (c == '|') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        fields.add(cur.toString());
        return fields.toArray(String[]::new);
    }

    private static ClinicalTextRecord extractPid(String[] pidFields, ClinicalParseResult result) {
        if (pidFields == null || pidFields.length < 4) {
            result.warn("missing PID segment");
            return null;
        }
        ClinicalTextRecord rec = new ClinicalTextRecord();
        rec.setSourceChannel("hl7-pid");
        if (pidFields.length > 3) rec.setMrn(pidFields[3]);
        if (pidFields.length > 5) rec.setDisplayName(pidFields[5]);
        if (pidFields.length > 13) rec.setPhone(pidFields[13]);
        return rec;
    }

    private static void indexObxAttachments(List<String[]> obxSegments, ClinicalParseResult result) {
        if (obxSegments == null) return;
        int idx = 0;
        for (String[] fields : obxSegments) {
            String key = "obx-" + (idx++);
            if (fields.length > 5 && fields[5] != null && !fields[5].isEmpty()) {
                result.putAttachment(key, fields[5].getBytes(StandardCharsets.UTF_8));
            }
        }
    }
}
