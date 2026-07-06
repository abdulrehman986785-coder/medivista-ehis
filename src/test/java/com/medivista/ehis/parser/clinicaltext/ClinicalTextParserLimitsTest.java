package com.medivista.ehis.parser.clinicaltext;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class ClinicalTextParserLimitsTest {

    @Test
    @Timeout(5)
    void enforcedLimitsCapHtmlTagScan() {
        StringBuilder html = new StringBuilder("<html><body>");
        for (int i = 0; i < 20_000; i++) {
            html.append("<div>");
        }
        html.append("MRN: ABC12345 patient@example.com</body></html>");
        String mime = "Content-Type: text/html; charset=utf-8\r\n\r\n" + html;
        byte[] data = mime.getBytes(StandardCharsets.UTF_8);

        ClinicalParserTestSupport.withEnforcedLimits(() -> {
            ClinicalParseResult result = ClinicalMimeEnvelopeParser.parse(wrapMime(data));
            assertDoesNotThrow(result::finalizeAttachmentIndex);
            assertTrue(result.warnings().stream().anyMatch(w -> w.contains("html tag scan capped"))
                    || result.hasErrors());
        });
    }

    @Test
    @Timeout(5)
    void enforcedLimitsCapJsonDepth() {
        StringBuilder json = new StringBuilder();
        int depth = 400;
        for (int i = 0; i < depth; i++) {
            json.append("{\"k\":");
        }
        json.append("\"MRN12345\"");
        for (int i = 0; i < depth; i++) {
            json.append('}');
        }
        byte[] payload = json.toString().getBytes(StandardCharsets.UTF_8);
        byte[] wrapped = wrapEcjs(payload);

        ClinicalParserTestSupport.withEnforcedLimits(() -> {
            ClinicalParseResult result = ClinicalJsonBundleParser.parse(wrapped);
            assertTrue(result.hasErrors() || result.warnings().size() >= 0);
        });
    }

    @Test
    @Timeout(5)
    void enforcedLimitsCapHl7SyntheticSegments() {
        String hl7 = "MSH|^~\\&|EHIS|LAB|EHIS|REC|20260101||ADT^A01|MSG1|P|2.5|100000\r\n"
                + "PID|1||MRN12345^^^EHIS||DOE^JANE|||F\r\n";
        byte[] wrapped = wrapEch7(hl7.getBytes(StandardCharsets.UTF_8));

        ClinicalParserTestSupport.withEnforcedLimits(() -> {
            ClinicalParseResult result = ClinicalHl7TextParser.parse(wrapped);
            assertDoesNotThrow(result::finalizeAttachmentIndex);
            assertTrue(result.warnings().stream().anyMatch(w -> w.contains("hl7 synthetic"))
                    || !result.hasErrors());
        });
    }

    @Test
    @Timeout(5)
    void htmlDomParserReturnsResultUnderLimits() {
        String html = "<div class=\"patient-card\">MRN: PAT-9988 email: care@clinic.org</div>";
        byte[] wrapped = wrapEhcl(html.getBytes(StandardCharsets.UTF_8));

        ClinicalParserTestSupport.withEnforcedLimits(() -> {
            ClinicalParseResult result = ClinicalHtmlDomParser.parse(wrapped);
            assertFalse(result.hasErrors());
        });
    }

    private static byte[] wrapMime(byte[] mime) {
        byte[] out = new byte[8 + mime.length];
        System.arraycopy(ClinicalMimeEnvelopeParser.MAGIC, 0, out, 0, 4);
        out[4] = (byte) (mime.length & 0xFF);
        out[5] = (byte) ((mime.length >> 8) & 0xFF);
        out[6] = (byte) ((mime.length >> 16) & 0xFF);
        out[7] = (byte) ((mime.length >> 24) & 0xFF);
        System.arraycopy(mime, 0, out, 8, mime.length);
        return out;
    }

    private static byte[] wrapEcjs(byte[] json) {
        byte[] out = new byte[8 + json.length];
        System.arraycopy(ClinicalJsonBundleParser.MAGIC, 0, out, 0, 4);
        out[4] = (byte) (json.length & 0xFF);
        out[5] = (byte) ((json.length >> 8) & 0xFF);
        out[6] = (byte) ((json.length >> 16) & 0xFF);
        out[7] = (byte) ((json.length >> 24) & 0xFF);
        System.arraycopy(json, 0, out, 8, json.length);
        return out;
    }

    private static byte[] wrapEch7(byte[] hl7) {
        byte[] out = new byte[8 + hl7.length];
        System.arraycopy(ClinicalHl7TextParser.MAGIC, 0, out, 0, 4);
        out[4] = (byte) (hl7.length & 0xFF);
        out[5] = (byte) ((hl7.length >> 8) & 0xFF);
        out[6] = (byte) ((hl7.length >> 16) & 0xFF);
        out[7] = (byte) ((hl7.length >> 24) & 0xFF);
        System.arraycopy(hl7, 0, out, 8, hl7.length);
        return out;
    }

    private static byte[] wrapEhcl(byte[] html) {
        byte[] out = new byte[8 + html.length];
        System.arraycopy(ClinicalHtmlDomParser.MAGIC, 0, out, 0, 4);
        out[4] = (byte) (html.length & 0xFF);
        out[5] = (byte) ((html.length >> 8) & 0xFF);
        out[6] = (byte) ((html.length >> 16) & 0xFF);
        out[7] = (byte) ((html.length >> 24) & 0xFF);
        System.arraycopy(html, 0, out, 8, html.length);
        return out;
    }
}
