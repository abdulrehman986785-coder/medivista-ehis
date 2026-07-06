package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Stateless parser entry points for JVM fuzz harnesses (no Spring context).
 */
public final class ClinicalFuzzEntryPoints {

    private static final ClinicalInboundEnvelopeParser ENVELOPE = new ClinicalInboundEnvelopeParser();
    private static final Ehmp2ArchiveParser EHMP2 = new Ehmp2ArchiveParser();
    private static final ClinicalParserFacade PARSERS = new ClinicalParserFacade();

    private ClinicalFuzzEntryPoints() {}

    /** Unified fuzz entry: EHMP2 archive, envelope, typed prefix, or heuristic routing. */
    public static void fuzzUnified(byte[] data) throws BinaryParseException {
        if (data == null || data.length == 0) {
            return;
        }
        if (EHMP2.looksLikeArchive(data)) {
            EHMP2.parse(data);
            return;
        }
        if (ENVELOPE.looksLikeEnvelope(data)) {
            ClinicalInboundEnvelopeParser.Envelope env = ENVELOPE.parse(data);
            PARSERS.parse(env.type(), env.payload());
            return;
        }
        if (data.length >= 2 && data[0] == 0x1F && data[1] == (byte) 0x8B) {
            ClinicalInboundEnvelopeParser.Envelope synthetic = ENVELOPE.parse(wrapGzipAsEnvelope(data));
            PARSERS.parse(synthetic.type(), synthetic.payload());
            return;
        }
        if (data[0] >= 0 && data[0] < ClinicalInputType.values().length && data.length > 4) {
            ClinicalInputType type = ClinicalInputType.values()[data[0]];
            byte[] inner = new byte[data.length - 1];
            System.arraycopy(data, 1, inner, 0, inner.length);
            PARSERS.parse(type, inner);
            return;
        }
        routeHeuristic(data);
    }

    public static void fuzzAuditReplay(byte[] data) throws BinaryParseException {
        parseWithEnvelopeFallback(ClinicalInputType.AUDIT_LOG_REPLAY, data);
    }

    private static void parseWithEnvelopeFallback(ClinicalInputType type, byte[] data) throws BinaryParseException {
        if (EHMP2.looksLikeArchive(data)) {
            EHMP2.parse(data);
        } else if (ENVELOPE.looksLikeEnvelope(data)) {
            ClinicalInboundEnvelopeParser.Envelope env = ENVELOPE.parse(data);
            PARSERS.parse(env.type(), env.payload());
        } else {
            PARSERS.parse(type, data);
        }
    }

    private static void routeHeuristic(byte[] data) throws BinaryParseException {
        String peek = new String(data, 0, Math.min(data.length, 8)).trim();
        if (peek.startsWith("{") || peek.startsWith("[")) {
            try {
                PARSERS.parse(ClinicalInputType.WEBHOOK_PAYLOAD, data);
            } catch (BinaryParseException ex) {
                PARSERS.parse(ClinicalInputType.OAUTH_CALLBACK, data);
            }
            return;
        }
        if (peek.startsWith("WHEN ") || peek.startsWith("when ")) {
            PARSERS.parse(ClinicalInputType.WORKFLOW_RULE_DSL, data);
            return;
        }
        if (peek.contains(":") && peek.contains("@")) {
            PARSERS.parse(ClinicalInputType.SUPPORT_EMAIL_MIME, data);
            return;
        }
        if (peek.contains(",") && peek.toLowerCase().contains("charge")) {
            PARSERS.parse(ClinicalInputType.CHARGE_IMPORT_CSV, data);
            return;
        }
        if (peek.startsWith("code=") || peek.contains("&state=")) {
            PARSERS.parse(ClinicalInputType.OAUTH_CALLBACK, data);
            return;
        }
        PARSERS.parse(ClinicalInputType.WEBHOOK_PAYLOAD, data);
    }

    private static byte[] wrapGzipAsEnvelope(byte[] gzipPayload) {
        ByteBuffer buf = ByteBuffer.allocate(16 + gzipPayload.length).order(ByteOrder.BIG_ENDIAN);
        buf.put(new byte[] {'E', 'H', 'I', 'S'});
        buf.put((byte) 1);
        buf.put((byte) ClinicalInputType.WEBHOOK_PAYLOAD.ordinal());
        buf.put((byte) 0x01);
        buf.put((byte) 0);
        buf.putInt(gzipPayload.length);
        buf.putInt(0);
        buf.put(gzipPayload);
        return buf.array();
    }
}
