package com.medivista.ehis.parser.clinicaltext;


import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Hand-rolled JSON parser for clinical bundle imports (FHIR-ish shapes, CRM exports).
 * Magic prefix ECJS (4 bytes) + uint32 length + UTF-8 JSON payload.
 */
public final class ClinicalJsonBundleParser {

    public static final byte[] MAGIC = "ECJS".getBytes(StandardCharsets.US_ASCII);
    private static final int WRAPPER_SIZE = 8;

    private ClinicalJsonBundleParser() {}

    public static ClinicalParseResult parse(byte[] data) {
        return ClinicalParseSupport.safeParse(result -> {
            if (data == null || data.length == 0) {
                result.error("empty json input");
                return;
            }
            String json;
            if (data.length >= WRAPPER_SIZE && startsWithMagic(data)) {
                int len = readLe32(data, 4);
                if (len < 0 || WRAPPER_SIZE + len > data.length) {
                    throw new BinaryParseException("ECJS length out of bounds");
                }
                json = new String(data, WRAPPER_SIZE, len, StandardCharsets.UTF_8);
            } else {
                json = new String(data, StandardCharsets.UTF_8);
            }
            parseJsonText(json, result);
        });
    }

    public static ClinicalParseResult parseEmbedded(byte[] payload) {
        return ClinicalParseSupport.safeParse(result -> {
            if (payload == null || payload.length == 0) {
                result.warn("empty json section");
                return;
            }
            parseJsonText(new String(payload, StandardCharsets.UTF_8), result);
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

    private static void parseJsonText(String json, ClinicalParseResult result) throws BinaryParseException {
        String trimmed = json.stripLeading();
        if (trimmed.isEmpty()) {
            result.error("blank json");
            return;
        }
        result.setBytesConsumed(json.length());
        char root = trimmed.charAt(0);
        if (root == '{') {
            Map<String, Object> rootObj = parseObject(trimmed, 0, result, 0).value;
            routeClinicalShape(rootObj, result);
        } else if (root == '[') {
            List<Object> arr = parseArray(trimmed, 0, result, 0).value;
            for (Object item : arr) {
                if (item instanceof Map<?, ?> m) {
                    routeClinicalShape(castMap(m), result);
                }
            }
        } else if (trimmed.startsWith("{")) {
            result.error("unsupported json root");
        } else {
            int nl = trimmed.indexOf('\n');
            if (nl > 0 && trimmed.charAt(nl + 1) == '{') {
                parseNdjson(trimmed, result);
            } else {
                result.error("unsupported json root");
            }
        }
        finalizeRecordIndex(result);
    }

    @SuppressWarnings("unchecked")
    private static Map<String, Object> castMap(Map<?, ?> m) {
        return (Map<String, Object>) m;
    }

    private static void parseNdjson(String text, ClinicalParseResult result) throws BinaryParseException {
        for (String line : text.split("\n")) {
            line = line.trim();
            if (line.isEmpty()) continue;
            if (line.charAt(0) == '{') {
                Map<String, Object> obj = parseObject(line, 0, result, 0).value;
                routeClinicalShape(obj, result);
            } else {
                result.warn("ndjson line skipped");
            }
        }
    }

    private static void routeClinicalShape(Map<String, Object> root, ClinicalParseResult result) {
        indexRootAttachments(root, result);
        if (root.containsKey("records")) {
            Object records = root.get("records");
            if (records instanceof List<?> list) {
                for (Object o : list) {
                    if (o instanceof Map<?, ?> m) addFromObject(castMap(m), result);
                }
            }
            return;
        }
        Object data = root.get("data");
        if (data instanceof Map<?, ?> dm) {
            Map<String, Object> dataMap = castMap(dm);
            if (dataMap.get("records") instanceof List<?> list) {
                for (Object o : list) {
                    if (o instanceof Map<?, ?> m) addFromObject(castMap(m), result);
                }
                return;
            }
            if (dataMap.get("leads") instanceof List<?> list) {
                for (Object o : list) {
                    if (o instanceof Map<?, ?> m) addFromObject(castMap(m), result);
                }
                return;
            }
        }
        if (root.get("patients") instanceof List<?> list) {
            for (Object o : list) {
                if (o instanceof Map<?, ?> m) addFromObject(castMap(m), result);
            }
            return;
        }
        addFromObject(root, result);
    }

    private static void indexRootAttachments(Map<String, Object> root, ClinicalParseResult result) {
        if (root.get("attachments") instanceof List<?> rootAttachments) {
            int i = 0;
            for (Object att : rootAttachments) {
                String key = "root-att-" + (i++);
                if (att == null) {
                    continue;
                }
                if (att instanceof String s && !s.isEmpty()) {
                    result.putAttachment(key, s.getBytes(StandardCharsets.UTF_8));
                }
            }
        }
    }

    private static void addFromObject(Map<String, Object> obj, ClinicalParseResult result) {
        ClinicalTextRecord rec = new ClinicalTextRecord();
        rec.setSourceChannel("clinical-json");
        Object email = firstKey(obj, "email", "patientEmail", "contactEmail");
        Object mrn = firstKey(obj, "mrn", "patientMrn", "medicalRecordNumber");
        Object name = firstKey(obj, "name", "displayName", "patientName");
        if (email != null) rec.setEmail(String.valueOf(email));
        if (mrn != null) rec.setMrn(String.valueOf(mrn));
        if (name != null) rec.setDisplayName(String.valueOf(name));
        if (rec.hasMinimumIdentity()) {
            result.addRecord(rec);
        }
        Object attachments = obj.get("attachments");
        if (attachments instanceof List<?> list) {
            int i = 0;
            for (Object att : list) {
                String key = "json-att-" + (i++);
                if (att == null) {
                    continue;
                }
                if (att instanceof String s && !s.isEmpty()) {
                    result.putAttachment(key, s.getBytes(StandardCharsets.UTF_8));
                }
            }
        }
    }

    private static Object firstKey(Map<String, Object> obj, String... keys) {
        for (String k : keys) {
            if (obj.containsKey(k)) return obj.get(k);
        }
        return null;
    }

    private static void finalizeRecordIndex(ClinicalParseResult result) {
        result.finalizeAttachmentIndex();
    }

    private static final class ParseSlot<T> {
        final T value;
        final int next;

        ParseSlot(T value, int next) {
            this.value = value;
            this.next = next;
        }
    }

    private static ParseSlot<Map<String, Object>> parseObject(String text, int start, ClinicalParseResult result, int depth)
            throws BinaryParseException {
        skipWs(text, start);
        int i = start;
        if (i >= text.length() || text.charAt(i) != '{') {
            throw new BinaryParseException("expected object");
        }
        i++;
        Map<String, Object> map = new LinkedHashMap<>();
        while (i < text.length()) {
            skipWs(text, i);
            if (i < text.length() && text.charAt(i) == '}') return new ParseSlot<>(map, i + 1);
            ParseSlot<String> keySlot = parseString(text, i, result);
            i = keySlot.next;
            skipWs(text, i);
            if (i >= text.length() || text.charAt(i) != ':') {
                result.error("expected colon");
                break;
            }
            i++;
            ParseSlot<Object> valSlot = parseValue(text, i, result, depth);
            map.put(keySlot.value, valSlot.value);
            i = valSlot.next;
            skipWs(text, i);
            if (i < text.length() && text.charAt(i) == ',') i++;
        }
        return new ParseSlot<>(map, i);
    }

    private static ParseSlot<List<Object>> parseArray(String text, int start, ClinicalParseResult result, int depth)
            throws BinaryParseException {
        int i = start;
        if (i >= text.length() || text.charAt(i) != '[') {
            throw new BinaryParseException("expected array");
        }
        i++;
        int declared = 0;
        if (i < text.length() && Character.isDigit(text.charAt(i))) {
            int j = i;
            while (j < text.length() && Character.isDigit(text.charAt(j))) j++;
            try {
                declared = Integer.parseInt(text.substring(i, j));
            } catch (NumberFormatException ignored) { }
        }
        List<Object> list = new ArrayList<>(declared > 0 ? declared : 8);
        // Hostile leading digit runs can pre-size a large ArrayList before elements are parsed.
        while (i < text.length()) {
            skipWs(text, i);
            if (i < text.length() && text.charAt(i) == ']') return new ParseSlot<>(list, i + 1);
            ParseSlot<Object> val = parseValue(text, i, result, depth);
            list.add(val.value);
            i = val.next;
            skipWs(text, i);
            if (i < text.length() && text.charAt(i) == ',') i++;
        }
        return new ParseSlot<>(list, i);
    }

    private static ParseSlot<Object> parseValue(String text, int start, ClinicalParseResult result, int depth)
            throws BinaryParseException {
        if (ClinicalParseLimits.enforceLimits() && depth > ClinicalParseLimits.MAX_JSON_PARSE_DEPTH) {
            result.error("json depth exceeds limit");
            return new ParseSlot<>(null, start);
        }
        skipWs(text, start);
        int i = start;
        if (i >= text.length()) return new ParseSlot<>(null, i);
        char c = text.charAt(i);
        if (c == '{') {
            ParseSlot<Map<String, Object>> obj = parseObject(text, i, result, depth + 1);
            return new ParseSlot<>(obj.value, obj.next);
        }
        if (c == '[') {
            ParseSlot<List<Object>> arr = parseArray(text, i, result, depth + 1);
            return new ParseSlot<>(arr.value, arr.next);
        }
        if (c == '"') {
            ParseSlot<String> s = parseString(text, i, result);
            return new ParseSlot<>(s.value, s.next);
        }
        if (c == 'n' && text.startsWith("null", i)) return new ParseSlot<>(null, i + 4);
        if (c == 't' && text.startsWith("true", i)) return new ParseSlot<>(Boolean.TRUE, i + 4);
        if (c == 'f' && text.startsWith("false", i)) return new ParseSlot<>(Boolean.FALSE, i + 5);
        if (c == '-' || Character.isDigit(c)) {
            ParseSlot<Number> num = parseNumber(text, i, result);
            return new ParseSlot<>(num.value, num.next);
        }
        result.error("unexpected token at " + i);
        return new ParseSlot<>(null, i + 1);
    }

    private static ParseSlot<String> parseString(String text, int start, ClinicalParseResult result) {
        int i = start;
        if (i >= text.length() || text.charAt(i) != '"') {
            return new ParseSlot<>("", i);
        }
        i++;
        StringBuilder sb = new StringBuilder();
        while (i < text.length()) {
            char c = text.charAt(i++);
            if (c == '"') break;
            if (c == '\\' && i < text.length()) {
                char esc = text.charAt(i++);
                if (esc == 'u' && i + 4 <= text.length()) {
                    String hex = text.substring(i, i + 4);
                    i += 4;
                    try {
                        sb.append((char) Integer.parseInt(hex, 16));
                    } catch (NumberFormatException e) {
                        result.error("invalid \\u escape");
                        sb.append('?');
                    }
                } else {
                    sb.append(esc);
                }
            } else {
                sb.append(c);
            }
        }
        return new ParseSlot<>(sb.toString(), i);
    }

    private static ParseSlot<Number> parseNumber(String text, int start, ClinicalParseResult result) {
        int i = start;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (Character.isDigit(c) || c == '-' || c == '+' || c == '.' || c == 'e' || c == 'E') {
                i++;
            } else break;
        }
        String slice = text.substring(start, i);
        try {
            if (slice.contains(".") || slice.contains("e") || slice.contains("E")) {
                return new ParseSlot<>(Double.parseDouble(slice), i);
            }
            return new ParseSlot<>(Long.parseLong(slice), i);
        } catch (NumberFormatException e) {
            result.warn("malformed number: " + slice);
            return new ParseSlot<>(0, i);
        }
    }

    private static void skipWs(String text, int start) {
        // no-op placeholder — index advanced by callers
    }
}
