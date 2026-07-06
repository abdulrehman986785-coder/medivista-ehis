package com.medivista.ehis.parser.clinicaltext;


import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * RFC4180-style CSV clinical roster import. ECCV magic wrapper or raw CSV bytes.
 */
public final class ClinicalCsvIngestParser {

    public static final byte[] MAGIC = "ECCV".getBytes(StandardCharsets.US_ASCII);
    private static final int WRAPPER_SIZE = 8;

    private static final Map<String, String> HEADER_ALIASES = Map.ofEntries(
            Map.entry("patient_email", "email"),
            Map.entry("email_address", "email"),
            Map.entry("mrn", "mrn"),
            Map.entry("medical_record_number", "mrn"),
            Map.entry("patient_name", "displayName"),
            Map.entry("full_name", "displayName"),
            Map.entry("phone", "phone"),
            Map.entry("mobile", "phone")
    );

    private ClinicalCsvIngestParser() {}

    public static ClinicalParseResult parse(byte[] data) {
        return ClinicalParseSupport.safeParse(result -> {
            if (data == null || data.length == 0) {
                result.error("empty csv");
                return;
            }
            String text;
            if (data.length >= WRAPPER_SIZE && startsWithMagic(data)) {
                int len = readLe32(data, 4);
                if (len < 0 || WRAPPER_SIZE + len > data.length) {
                    throw new BinaryParseException("ECCV length out of bounds");
                }
                text = new String(data, WRAPPER_SIZE, len, StandardCharsets.UTF_8);
            } else {
                text = new String(data, StandardCharsets.UTF_8);
            }
            parseCsvText(text, result);
        });
    }

    public static ClinicalParseResult parseEmbedded(byte[] payload) {
        return ClinicalParseSupport.safeParse(result -> {
            if (payload == null || payload.length == 0) {
                result.warn("empty csv section");
                return;
            }
            parseCsvText(new String(payload, StandardCharsets.UTF_8), result);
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

    private static void parseCsvText(String text, ClinicalParseResult result) throws BinaryParseException {
        if (text.isBlank()) {
            result.error("blank csv");
            return;
        }
        result.setBytesConsumed(text.length());
        char delimiter = detectDelimiter(text);
        List<String[]> rows = parseRows(text, delimiter);
        if (rows.isEmpty()) {
            result.error("no rows");
            return;
        }
        result.setLinesProcessed(rows.size());
        String[] header = normalizeHeader(rows.get(0));
        for (int r = 1; r < rows.size(); r++) {
            String[] cols = rows.get(r);
            ClinicalTextRecord rec = mapRow(header, cols, result);
            if (rec != null && rec.hasMinimumIdentity()) {
                result.addRecord(rec);
            }
            if (cols.length > header.length) {
                result.warn("csv row overflow columns");
            }
        }
        result.finalizeAttachmentIndex();
    }

    private static char detectDelimiter(String text) {
        int commas = 0, semis = 0, tabs = 0;
        int sample = Math.min(text.length(), 512);
        for (int i = 0; i < sample; i++) {
            char c = text.charAt(i);
            if (c == ',') commas++;
            else if (c == ';') semis++;
            else if (c == '\t') tabs++;
        }
        if (tabs >= commas && tabs >= semis) return '\t';
        if (semis > commas) return ';';
        return ',';
    }

    private static List<String[]> parseRows(String text, char delimiter) {
        List<String[]> rows = new ArrayList<>();
        List<String> curRow = new ArrayList<>();
        StringBuilder field = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (inQuotes) {
                if (c == '"') {
                    if (i + 1 < text.length() && text.charAt(i + 1) == '"') {
                        field.append('"');
                        i++;
                    } else {
                        inQuotes = false;
                    }
                } else {
                    field.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == delimiter) {
                curRow.add(field.toString());
                field.setLength(0);
            } else if (c == '\n' || c == '\r') {
                if (c == '\r' && i + 1 < text.length() && text.charAt(i + 1) == '\n') i++;
                curRow.add(field.toString());
                field.setLength(0);
                rows.add(curRow.toArray(String[]::new));
                curRow = new ArrayList<>();
            } else {
                field.append(c);
            }
        }
        if (field.length() > 0 || !curRow.isEmpty()) {
            curRow.add(field.toString());
            rows.add(curRow.toArray(String[]::new));
        }
        return rows;
    }

    private static String[] normalizeHeader(String[] raw) {
        String[] out = new String[raw.length];
        for (int i = 0; i < raw.length; i++) {
            String key = raw[i].trim().toLowerCase(Locale.ROOT);
            out[i] = HEADER_ALIASES.getOrDefault(key, key);
        }
        return out;
    }

    private static ClinicalTextRecord mapRow(String[] header, String[] cols, ClinicalParseResult result) {
        Map<String, String> map = new LinkedHashMap<>();
        for (int i = 0; i < header.length; i++) {
            String val = i < cols.length ? cols[i] : null;
            map.put(header[i], val);
        }
        ClinicalTextRecord rec = new ClinicalTextRecord();
        rec.setSourceChannel("clinical-csv");
        rec.setEmail(map.get("email"));
        rec.setMrn(map.get("mrn"));
        rec.setDisplayName(map.get("displayName"));
        rec.setPhone(map.get("phone"));
        if (!rec.hasMinimumIdentity()) {
            result.warn("csv row missing identity");
        }
        return rec;
    }
}
