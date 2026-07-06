package com.medivista.ehis.parser.clinicaltext;


import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Clinical HTML DOM parser for saved portal pages, discharge summaries, and SERP captures.
 * EHCL-wrapped or raw HTML bytes — mirrors LeadForge HtmlLeadExtractor architecture.
 */
public final class ClinicalHtmlDomParser {

    public static final byte[] MAGIC = "EHCL".getBytes(StandardCharsets.US_ASCII);
    private static final int WRAPPER_SIZE = 8;

    private static final Pattern TAG_PATTERN = Pattern.compile("<([a-zA-Z][\\w:-]*)([^>]*)>", Pattern.DOTALL);
    private static final Pattern ATTR_PATTERN = Pattern.compile(
            "([a-zA-Z_:][\\w:.-]*)\\s*=\\s*(\"([^\"]*)\"|'([^']*)'|([^\\s>]+))");
    private static final Pattern EMAIL = Pattern.compile("[a-zA-Z0-9._%+-]+@[a-zA-Z0-9.-]+\\.[a-zA-Z]{2,}");
    private static final Pattern MRN = Pattern.compile("MRN[\\s:=]*([A-Za-z0-9-]{4,20})", Pattern.CASE_INSENSITIVE);

    private ClinicalHtmlDomParser() {}

    public static ClinicalParseResult parse(byte[] data) {
        return ClinicalParseSupport.safeParse(result -> {
            if (data == null || data.length == 0) {
                result.error("empty html");
                return;
            }
            String html = unwrapHtml(data, result);
            if (html == null) {
                return;
            }
            parseHtmlString(html, result);
        });
    }

    public static void parseHtmlString(String html, ClinicalParseResult result) {
        result.setBytesConsumed(html.length());
        Document doc = parseDocument(html, result);
        List<ClinicalTextRecord> cards = extractClinicalCards(doc, result);
        for (ClinicalTextRecord rec : cards) {
            rec.setSourceChannel("clinical-html");
            result.addRecord(rec);
        }
        if (cards.isEmpty()) {
            ClinicalTextRecord fallback = extractFromPlainText(stripTags(html), result);
            if (fallback != null) {
                fallback.setSourceChannel("clinical-html");
                result.addRecord(fallback);
            }
        }
        result.setLinesProcessed(html.split("\\r?\\n").length);
    }

    private static String unwrapHtml(byte[] data, ClinicalParseResult result) {
        if (data.length >= WRAPPER_SIZE && startsWithMagic(data)) {
            int len = (data[4] & 0xFF) | ((data[5] & 0xFF) << 8) | ((data[6] & 0xFF) << 16) | ((data[7] & 0xFF) << 24);
            if (len < 0 || WRAPPER_SIZE + len > data.length) {
                result.error("EHCL length out of bounds");
                return null;
            }
            return new String(data, WRAPPER_SIZE, len, StandardCharsets.UTF_8);
        }
        return new String(data, StandardCharsets.UTF_8);
    }

    private static boolean startsWithMagic(byte[] data) {
        for (int i = 0; i < MAGIC.length; i++) {
            if (data[i] != MAGIC[i]) {
                return false;
            }
        }
        return true;
    }

    private static Document parseDocument(String html, ClinicalParseResult result) {
        Document doc = new Document();
        Matcher m = TAG_PATTERN.matcher(html);
        List<Element> stack = new ArrayList<>();
        stack.add(doc.root);
        int lastEnd = 0;
        while (m.find()) {
            if (m.start() > lastEnd) {
                String text = html.substring(lastEnd, m.start());
                if (!stack.isEmpty()) {
                    stack.get(stack.size() - 1).appendText(text);
                }
            }
            String tag = m.group(1).toLowerCase(Locale.ROOT);
            String attrsRaw = m.group(2);
            boolean closing = attrsRaw.startsWith("/") || tag.startsWith("/");
            if (tag.startsWith("/")) {
                tag = tag.substring(1);
            }
            if (closing || attrsRaw.trim().startsWith("/")) {
                if (stack.size() > 1) {
                    stack.remove(stack.size() - 1);
                }
            } else {
                Element el = new Element(tag);
                parseAttributes(el, attrsRaw);
                stack.get(stack.size() - 1).children.add(el);
                if (!isVoid(tag) && !attrsRaw.endsWith("/")) {
                    if (stack.size() >= ClinicalParseLimits.MAX_HTML_DOM_DEPTH) {
                        result.warn("html dom nesting exceeds limit");
                        if (!ClinicalParseLimits.enforceLimits()) {
                            stack.add(el);
                        }
                    } else {
                        stack.add(el);
                    }
                }
            }
            lastEnd = m.end();
        }
        if (lastEnd < html.length() && !stack.isEmpty()) {
            stack.get(stack.size() - 1).appendText(html.substring(lastEnd));
        }
        return doc;
    }

    private static boolean isVoid(String tag) {
        return switch (tag) {
            case "br", "hr", "img", "input", "meta", "link" -> true;
            default -> false;
        };
    }

    private static void parseAttributes(Element el, String raw) {
        Matcher am = ATTR_PATTERN.matcher(raw);
        while (am.find()) {
            String name = am.group(1).toLowerCase(Locale.ROOT);
            String val = am.group(3) != null ? am.group(3) : am.group(4) != null ? am.group(4) : am.group(5);
            if (val != null) {
                el.attributes.put(name, decodeEntities(val));
            }
        }
    }

    private static String decodeEntities(String s) {
        if (s == null) {
            return "";
        }
        String out = s.replace("&amp;", "&").replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&#39;", "'").replace("&nbsp;", " ");
        Pattern num = Pattern.compile("&#(\\d+);");
        Matcher m = num.matcher(out);
        StringBuffer sb = new StringBuffer();
        while (m.find()) {
            m.appendReplacement(sb, Matcher.quoteReplacement(String.valueOf((char) Integer.parseInt(m.group(1)))));
        }
        m.appendTail(sb);
        return sb.toString();
    }

    private static List<ClinicalTextRecord> extractClinicalCards(Document doc, ClinicalParseResult result) {
        List<ClinicalTextRecord> out = new ArrayList<>();
        collectCards(doc.root, out, result);
        return out;
    }

    private static void collectCards(Element el, List<ClinicalTextRecord> out, ClinicalParseResult result) {
        String cls = el.attributes.getOrDefault("class", "");
        if (cls.contains("clinical-note") || cls.contains("patient-card") || cls.contains("lead-card")) {
            ClinicalTextRecord rec = extractFromPlainText(el.text(), result);
            if (rec != null) {
                out.add(rec);
            }
        }
        for (Element child : el.children) {
            collectCards(child, out, result);
        }
    }

    private static ClinicalTextRecord extractFromPlainText(String text, ClinicalParseResult result) {
        if (text == null || text.isBlank()) {
            return null;
        }
        ClinicalTextRecord rec = new ClinicalTextRecord();
        Matcher email = EMAIL.matcher(text);
        if (email.find()) {
            rec.setEmail(email.group());
        }
        Matcher mrn = MRN.matcher(text);
        if (mrn.find()) {
            rec.setMrn(mrn.group(1));
        }
        if (!rec.hasMinimumIdentity()) {
            result.warn("html card missing identity");
            return null;
        }
        return rec;
    }

    private static String stripTags(String html) {
        return html.replaceAll("<[^>]+>", " ").replaceAll("\\s+", " ").trim();
    }

    private static final class Document {
        final Element root = new Element("root");
    }

    private static final class Element {
        final String tag;
        final java.util.Map<String, String> attributes = new java.util.LinkedHashMap<>();
        final List<Element> children = new ArrayList<>();
        final StringBuilder text = new StringBuilder();

        Element(String tag) {
            this.tag = tag;
        }

        void appendText(String chunk) {
            if (chunk != null) {
                text.append(chunk);
            }
        }

        String text() {
            StringBuilder sb = new StringBuilder(text);
            for (Element c : children) {
                sb.append(' ').append(c.text());
            }
            return sb.toString().trim();
        }
    }
}
