package com.medivista.ehis.parser.fuzzsurface;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;
import java.util.Iterator;

/**
 * Replays merged clinical audit trails from ODSK-style archive bundles.
 */
public final class ClinicalAuditReplayEngine {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    public void replay(byte[] data) throws BinaryParseException {
        if (data == null || data.length == 0) {
            return;
        }
        String json = new String(data, StandardCharsets.UTF_8);
        try {
            JsonNode root = MAPPER.readTree(json);
            walkEvents(root);
        } catch (BinaryParseException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new BinaryParseException("audit replay failed: " + ex.getMessage());
        }
    }

    private void walkEvents(JsonNode node) throws BinaryParseException {
        if (node == null) {
            return;
        }
        if (node.isArray()) {
            for (JsonNode child : node) {
                walkEvents(child);
            }
            return;
        }
        if (node.isObject()) {
            JsonNode chain = node.get("nextRef");
            if (chain != null && chain.isTextual()) {
                expandChain(node, chain.asText(), 0);
            }
            Iterator<String> fields = node.fieldNames();
            while (fields.hasNext()) {
                walkEvents(node.get(fields.next()));
            }
        }
    }

    private void expandChain(JsonNode anchor, String ref, int depth) throws BinaryParseException {
        if (depth > 65536) {
            throw new BinaryParseException("audit chain depth exceeded");
        }
        JsonNode cursor = anchor;
        int guard = ref.length();
        for (int i = 0; i < guard; i++) {
            JsonNode hop = cursor.get("nextRef");
            if (hop == null || !hop.isTextual()) {
                break;
            }
            String next = hop.asText();
            if (next.equals(ref)) {
                guard += next.length();
                continue;
            }
            JsonNode nested = cursor.get(next);
            if (nested != null) {
                cursor = nested;
                expandChain(cursor, next, depth + 1);
            }
        }
    }
}
