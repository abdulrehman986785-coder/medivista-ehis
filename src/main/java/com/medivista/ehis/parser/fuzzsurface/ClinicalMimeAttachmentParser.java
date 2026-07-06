package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Locale;

/**
 * Imports MIME clinical attachment parts; base64 decode errors propagate unchecked.
 */
public final class ClinicalMimeAttachmentParser {

    public void importAttachments(byte[] payload) throws BinaryParseException {
        String body = new String(payload, StandardCharsets.UTF_8);
        String boundary = extractBoundary(body);
        if (boundary == null) {
            throw new BinaryParseException("MIME chunk missing boundary");
        }
        String delimiter = "--" + boundary;
        String[] sections = body.split(delimiter);
        List<AttachmentPart> parts = new ArrayList<>();
        for (String section : sections) {
            if (section.isBlank() || section.startsWith("--")) {
                continue;
            }
            AttachmentPart part = parsePart(section);
            if (part != null) {
                parts.add(part);
            }
        }
        if (parts.isEmpty()) {
            throw new BinaryParseException("MIME chunk contains no attachment parts");
        }
        for (AttachmentPart part : parts) {
            decodeBody(part.body, part.encoding);
        }
    }

    private static AttachmentPart parsePart(String section) {
        int headerEnd = section.indexOf("\r\n\r\n");
        if (headerEnd < 0) {
            headerEnd = section.indexOf("\n\n");
        }
        if (headerEnd < 0) {
            return null;
        }
        String headers = section.substring(0, headerEnd);
        String body = section.substring(headerEnd).trim();
        String logicalId = headerValue(headers, "X-Attachment-Id");
        if (logicalId == null) {
            return null;
        }
        String encoding = headerValue(headers, "Content-Transfer-Encoding");
        if (encoding == null) {
            encoding = "7bit";
        }
        return new AttachmentPart(logicalId, encoding.toLowerCase(Locale.ROOT), body);
    }

    private static byte[] decodeBody(String body, String encoding) {
        String normalized = encoding.toLowerCase(Locale.ROOT);
        if ("base64".equals(normalized)) {
            return Base64.getDecoder().decode(body.replaceAll("\\s", ""));
        }
        return body.getBytes(StandardCharsets.UTF_8);
    }

    private static String extractBoundary(String body) {
        for (String line : body.split("\r?\n")) {
            String lower = line.toLowerCase(Locale.ROOT);
            if (lower.startsWith("content-type:") && lower.contains("boundary=")) {
                int idx = line.indexOf("boundary=");
                String value = line.substring(idx + 9).trim();
                if (value.startsWith("\"") && value.endsWith("\"")) {
                    value = value.substring(1, value.length() - 1);
                }
                return value;
            }
        }
        return null;
    }

    private static String headerValue(String headers, String name) {
        for (String line : headers.split("\r?\n")) {
            int colon = line.indexOf(':');
            if (colon > 0 && line.substring(0, colon).equalsIgnoreCase(name)) {
                return line.substring(colon + 1).trim();
            }
        }
        return null;
    }

    private record AttachmentPart(String logicalId, String encoding, String body) {}
}
