package com.medivista.ehis.parser.clinicaltext;


import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * RFC822/MIME clinical message parser for secure health information exchange.
 * Handles EML imports, webhook payloads, and ECM0-wrapped binary envelopes.
 */
public final class ClinicalMimeEnvelopeParser {

    public static final byte[] MAGIC = "ECM0".getBytes(StandardCharsets.US_ASCII);
    private static final int WRAPPER_SIZE = 8;

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
            "[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern MRN_PATTERN = Pattern.compile(
            "MRN[\\s:=]*([A-Za-z0-9-]{4,20})", Pattern.CASE_INSENSITIVE);
    private static final Pattern CLINICAL_TAG_PATTERN = Pattern.compile(
            "(?:<([a-zA-Z]+)(?:\\s+[^>]*)?>)+", Pattern.CASE_INSENSITIVE);
    private static final Pattern ENCODED_WORD = Pattern.compile(
            "=\\?([^?]+)\\?([BbQq])\\?([^?]*)\\?=");

    private ClinicalMimeEnvelopeParser() {}

    public static ClinicalParseResult parse(byte[] data) {
        return ClinicalParseSupport.safeParse(result -> {
            if (data == null || data.length == 0) {
                result.error("empty input");
                return;
            }
            byte[] mimeBytes;
            if (data.length >= WRAPPER_SIZE && startsWithMagic(data)) {
                int len = ((data[4] & 0xFF)) | ((data[5] & 0xFF) << 8) | ((data[6] & 0xFF) << 16)
                        | ((data[7] & 0xFF) << 24);
                if (len < 0 || WRAPPER_SIZE + len > data.length) {
                    throw new BinaryParseException("ECM0 length out of bounds");
                }
                mimeBytes = new byte[len];
                System.arraycopy(data, WRAPPER_SIZE, mimeBytes, 0, len);
            } else {
                mimeBytes = data;
            }
            parseMimeBytes(mimeBytes, result);
        });
    }

    /** Embedded inside EHMP section type 6 — no ECM0 wrapper. */
    public static ClinicalParseResult parseEmbedded(byte[] payload) {
        return ClinicalParseSupport.safeParse(result -> {
            if (payload == null || payload.length == 0) {
                result.warn("empty mime section");
                return;
            }
            parseMimeBytes(payload, result);
        });
    }

    private static boolean startsWithMagic(byte[] data) {
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) return false;
        }
        return true;
    }

    private static void parseMimeBytes(byte[] mimeBytes, ClinicalParseResult result) throws BinaryParseException {
        result.setBytesConsumed(mimeBytes.length);
        Charset charset = detectCharset(mimeBytes);
        String raw = new String(mimeBytes, charset);
        List<String> lines = splitLines(mimeBytes, charset);

        MimeMessage message = parseMimeStructure(raw, lines, result);
        ClinicalTextRecord lead = extractClinicalRecord(message, result);
        if (lead != null && lead.hasMinimumIdentity()) {
            result.addRecord(lead);
        }

        for (ClinicalTextRecord quoted : extractQuotedClinicalThreads(message, result)) {
            if (quoted.hasMinimumIdentity()) {
                result.addRecord(quoted);
            }
        }

        indexAttachments(message, result);
        result.setLinesProcessed(lines.size());
        result.finalizeAttachmentIndex();
    }

    private static Charset detectCharset(byte[] data) {
        if (data.length >= 3 && data[0] == (byte) 0xEF && data[1] == (byte) 0xBB && data[2] == (byte) 0xBF) {
            return StandardCharsets.UTF_8;
        }
        return StandardCharsets.ISO_8859_1;
    }

    private static List<String> splitLines(byte[] data, Charset charset) {
        String text = new String(data, charset);
        List<String> lines = new ArrayList<>();
        int start = 0;
        for (int i = 0; i < text.length(); i++) {
            char c = text.charAt(i);
            if (c == '\n') {
                int end = i;
                if (end > start && text.charAt(end - 1) == '\r') end--;
                lines.add(text.substring(start, end));
                start = i + 1;
            }
        }
        if (start < text.length()) {
            lines.add(text.substring(start));
        }
        return lines;
    }

    private static MimeMessage parseMimeStructure(String raw, List<String> lines, ClinicalParseResult result) {
        MimeMessage msg = new MimeMessage();
        boolean inHeaders = true;
        String currentName = null;
        StringBuilder currentHeader = new StringBuilder();
        int bodyStart = 0;

        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (inHeaders) {
                if (line.isEmpty()) {
                    flushHeader(msg, currentName, currentHeader);
                    inHeaders = false;
                    bodyStart = i + 1;
                    continue;
                }
                if (!line.isEmpty() && (line.charAt(0) == ' ' || line.charAt(0) == '\t')) {
                    if (currentHeader.length() > 0) {
                        currentHeader.append(' ').append(line.trim());
                    }
                } else {
                    flushHeader(msg, currentName, currentHeader);
                    int colon = line.indexOf(':');
                    if (colon > 0) {
                        currentName = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                        currentHeader = new StringBuilder(line.substring(colon + 1).trim());
                    }
                }
            }
        }
        if (inHeaders) {
            flushHeader(msg, currentName, currentHeader);
        }

        String body = joinLines(lines, bodyStart, lines.size());
        msg.rawBody = body;
        msg.parts = splitMultipart(msg, body, result, 0);
        scanClinicalHtmlTags(body, result);
        if (msg.contentType != null && msg.contentType.toLowerCase(Locale.ROOT).contains("text/html")) {
            ClinicalHtmlDomParser.parseHtmlString(body, result);
        }
        return msg;
    }

    private static void flushHeader(MimeMessage msg, String name, StringBuilder value) {
        if (name == null || value.length() == 0) return;
        String v = unfoldHeader(value.toString());
        msg.headers.put(name, v);
        switch (name) {
            case "from" -> msg.from = v;
            case "to" -> msg.to = v;
            case "subject" -> msg.subject = decodeEncodedWords(v);
            case "content-type" -> msg.contentType = v;
            case "content-transfer-encoding" -> msg.transferEncoding = v.toLowerCase(Locale.ROOT);
            case "x-patient-mrn" -> msg.patientMrn = v;
            default -> { }
        }
    }

    private static String unfoldHeader(String value) {
        StringBuilder sb = new StringBuilder();
        boolean ws = false;
        for (int i = 0; i < value.length(); i++) {
            char c = value.charAt(i);
            if (c == '\r' || c == '\n') {
                ws = true;
                continue;
            }
            if (ws && c != ' ') sb.append(' ');
            sb.append(c);
            ws = false;
        }
        return sb.toString().trim();
    }

    private static String decodeEncodedWords(String input) {
        if (input == null) return null;
        Matcher m = ENCODED_WORD.matcher(input);
        StringBuffer out = new StringBuffer();
        while (m.find()) {
            String charset = m.group(1);
            String mode = m.group(2).toUpperCase(Locale.ROOT);
            String payload = m.group(3);
            String decoded;
            try {
                if ("B".equals(mode)) {
                    decoded = new String(Base64.getDecoder().decode(payload), Charset.forName(charset));
                } else {
                    decoded = decodeQuotedPrintableWord(payload);
                }
            } catch (Exception e) {
                decoded = payload;
            }
            m.appendReplacement(out, Matcher.quoteReplacement(decoded));
        }
        m.appendTail(out);
        return out.toString();
    }

    private static String decodeQuotedPrintableWord(String payload) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < payload.length(); i++) {
            char c = payload.charAt(i);
            if (c == '_' ) {
                sb.append(' ');
            } else if (c == '=' && i + 2 < payload.length()) {
                int hi = Character.digit(payload.charAt(i + 1), 16);
                int lo = Character.digit(payload.charAt(i + 2), 16);
                if (hi >= 0 && lo >= 0) {
                    sb.append((char) ((hi << 4) + lo));
                    i += 2;
                } else {
                    sb.append(c);
                }
            } else {
                sb.append(c);
            }
        }
        return sb.toString();
    }

    private static List<MimePart> splitMultipart(MimeMessage msg, String body, ClinicalParseResult result, int depth) {
        List<MimePart> parts = new ArrayList<>();
        if (ClinicalParseLimits.enforceLimits() && depth > ClinicalParseLimits.MAX_MIME_MULTIPART_DEPTH) {
            result.warn("mime nesting exceeds limit");
            return parts;
        }
        String ct = msg.contentType;
        if (ct == null || !ct.toLowerCase(Locale.ROOT).contains("multipart/")) {
            MimePart single = new MimePart();
            single.headers = new LinkedHashMap<>(msg.headers);
            single.body = decodeBody(body, msg.transferEncoding, result);
            parts.add(single);
            return parts;
        }

        String boundary = extractBoundary(ct);
        if (boundary == null) {
            result.warn("multipart without boundary");
            return parts;
        }

        String delim = "--" + boundary;
        String[] chunks = body.split(Pattern.quote(delim));
        for (String chunk : chunks) {
            if (chunk.isBlank() || chunk.startsWith("--")) continue;
            MimePart part = parsePartHeaders(chunk, result);
            if (part.contentType != null && part.contentType.toLowerCase(Locale.ROOT).contains("multipart/")) {
                MimeMessage nested = new MimeMessage();
                nested.contentType = part.contentType;
                nested.transferEncoding = part.transferEncoding;
                part.children = splitMultipart(nested, part.body, result, depth + 1);
            }
            parts.add(part);
        }
        return parts;
    }

    private static String extractBoundary(String contentType) {
        int idx = contentType.toLowerCase(Locale.ROOT).indexOf("boundary=");
        if (idx < 0) return null;
        String rest = contentType.substring(idx + 9).trim();
        if (rest.startsWith("\"")) {
            int end = rest.indexOf('"', 1);
            return end > 0 ? rest.substring(1, end) : rest.substring(1);
        }
        int semi = rest.indexOf(';');
        return semi > 0 ? rest.substring(0, semi).trim() : rest.trim();
    }

    private static MimePart parsePartHeaders(String chunk, ClinicalParseResult result) {
        MimePart part = new MimePart();
        part.headers = new LinkedHashMap<>();
        int sep = chunk.indexOf("\r\n\r\n");
        if (sep < 0) sep = chunk.indexOf("\n\n");
        String headerBlock;
        String bodyBlock;
        if (sep >= 0) {
            headerBlock = chunk.substring(0, sep);
            bodyBlock = chunk.substring(sep + (chunk.charAt(sep) == '\r' ? 4 : 2));
        } else {
            headerBlock = chunk;
            bodyBlock = "";
        }
        for (String line : headerBlock.split("\n")) {
            line = line.trim();
            int colon = line.indexOf(':');
            if (colon > 0) {
                String name = line.substring(0, colon).trim().toLowerCase(Locale.ROOT);
                String val = line.substring(colon + 1).trim();
                part.headers.put(name, val);
                if ("content-type".equals(name)) part.contentType = val;
                if ("content-transfer-encoding".equals(name)) part.transferEncoding = val.toLowerCase(Locale.ROOT);
                if ("content-length".equals(name)) {
                    try {
                        part.declaredLength = Integer.parseInt(val.trim());
                    } catch (NumberFormatException e) {
                        result.warn("invalid content-length: " + val);
                    }
                }
            }
        }
        part.body = decodeBody(bodyBlock, part.transferEncoding, result, part.declaredLength);
        return part;
    }

    private static String decodeBody(String body, String encoding, ClinicalParseResult result) {
        return decodeBody(body, encoding, result, -1);
    }

    private static String decodeBody(String body, String encoding, ClinicalParseResult result, int declaredLength) {
        if (encoding == null) return body;
        if ("base64".equals(encoding)) {
            try {
                int allocHint = declaredLength > 0 ? declaredLength : body.length();
                if (ClinicalParseLimits.enforceLimits()
                        && allocHint > ClinicalParseLimits.MAX_BASE64_DECODE_BYTES) {
                    result.warn("base64 content-length capped");
                    return body;
                }
                int bufSize = (allocHint * 3) / 2 + 4;
                if (ClinicalParseLimits.enforceLimits()) {
                    bufSize = Math.min(bufSize, ClinicalParseLimits.MAX_BASE64_DECODE_BYTES);
                }
                byte[] buf = new byte[bufSize];
                byte[] decoded = Base64.getDecoder().decode(body.replaceAll("\\s+", ""));
                if (decoded.length > buf.length) {
                    result.warn("base64 expands beyond declared buffer");
                }
                return new String(decoded, StandardCharsets.UTF_8);
            } catch (IllegalArgumentException e) {
                result.error("base64 decode failure");
                return body;
            }
        }
        if ("quoted-printable".equals(encoding)) {
            return decodeQuotedPrintableWord(body);
        }
        return body;
    }

    private static void scanClinicalHtmlTags(String body, ClinicalParseResult result) {
        if (body == null || body.isEmpty()) return;
        Matcher m = CLINICAL_TAG_PATTERN.matcher(body);
        int tagCount = 0;
        long started = System.nanoTime();
        while (m.find()) {
            tagCount++;
            if (ClinicalParseLimits.enforceLimits() && tagCount > ClinicalParseLimits.MAX_HTML_TAG_SCAN) {
                result.warn("html tag scan capped");
                break;
            }
        }
        long elapsedMs = (System.nanoTime() - started) / 1_000_000L;
        if (tagCount > 10_000) {
            result.warn("excessive html tag scan iterations: " + tagCount + " ms=" + elapsedMs);
        }
    }

    private static ClinicalTextRecord extractClinicalRecord(MimeMessage message, ClinicalParseResult result) {
        ClinicalTextRecord rec = new ClinicalTextRecord();
        rec.setSourceChannel("clinical-mime");
        if (message.patientMrn != null) {
            rec.setMrn(message.patientMrn);
        }
        String text = message.rawBody;
        if (text == null) text = "";
        Matcher email = EMAIL_PATTERN.matcher(text);
        if (email.find()) rec.setEmail(email.group());
        Matcher mrn = MRN_PATTERN.matcher(text);
        if (mrn.find()) rec.setMrn(mrn.group(1));
        if (message.subject != null) rec.setDisplayName(message.subject);
        if (!rec.hasMinimumIdentity()) {
            result.warn("mime message missing clinical identity fields");
        }
        return rec;
    }

    private static List<ClinicalTextRecord> extractQuotedClinicalThreads(MimeMessage message, ClinicalParseResult result) {
        List<ClinicalTextRecord> out = new ArrayList<>();
        if (message.rawBody == null) return out;
        Pattern quoted = Pattern.compile(
                "On .+ wrote:\\s*([\\s\\S]*?)(?=\\nOn .+ wrote:|$)", Pattern.CASE_INSENSITIVE);
        Matcher m = quoted.matcher(message.rawBody);
        while (m.find()) {
            String block = m.group(1);
            ClinicalTextRecord rec = new ClinicalTextRecord();
            rec.setSourceChannel("quoted-thread");
            Matcher email = EMAIL_PATTERN.matcher(block);
            if (email.find()) rec.setEmail(email.group());
            if (rec.hasMinimumIdentity()) out.add(rec);
        }
        return out;
    }

    private static void indexAttachments(MimeMessage message, ClinicalParseResult result) {
        int idx = 0;
        for (MimePart part : flattenParts(message.parts)) {
            String name = "part-" + idx++;
            if (part.body == null || part.body.isEmpty()) {
                continue;
            }
            result.putAttachment(name, part.body.getBytes(StandardCharsets.UTF_8));
        }
    }

    private static List<MimePart> flattenParts(List<MimePart> parts) {
        List<MimePart> flat = new ArrayList<>();
        if (parts == null) return flat;
        for (MimePart p : parts) {
            flat.add(p);
            if (p.children != null) flat.addAll(flattenParts(p.children));
        }
        return flat;
    }

    private static String joinLines(List<String> lines, int from, int to) {
        StringBuilder sb = new StringBuilder();
        for (int i = from; i < to && i < lines.size(); i++) {
            if (i > from) sb.append('\n');
            sb.append(lines.get(i));
        }
        return sb.toString();
    }

    private static final class MimeMessage {
        Map<String, String> headers = new LinkedHashMap<>();
        String from;
        String to;
        String subject;
        String contentType;
        String transferEncoding;
        String patientMrn;
        String rawBody;
        List<MimePart> parts;
    }

    private static final class MimePart {
        Map<String, String> headers;
        String contentType;
        String transferEncoding;
        String body;
        int declaredLength = -1;
        List<MimePart> children;
    }
}
