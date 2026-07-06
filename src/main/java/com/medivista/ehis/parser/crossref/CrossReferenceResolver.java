package com.medivista.ehis.parser.crossref;

import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphDocument;
import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphSection;
import com.medivista.ehis.parser.crossref.model.ResolvedCrossReferenceGraph;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Canonicalizes clinical code aliases and materializes a resolved reference graph
 * used by downstream index builders and export serializers.
 */
public final class CrossReferenceResolver {

    private static final int ROLLING_CHECKPOINT = 0x04;

    private CrossReferenceResolver() {}

    public static ResolvedCrossReferenceGraph resolve(CrossReferenceGraphDocument document) {
        List<CrossReferenceGraphSection> sections = document.sections();
        Map<Integer, byte[]> payloads = document.payloads();
        Map<String, Integer> aliasOwner = new LinkedHashMap<>();
        Map<Integer, Integer> canonicalId = new HashMap<>();
        Map<Integer, Integer> preCanonicalXref = new HashMap<>();
        Map<Integer, SlotState> slotStates = new HashMap<>();

        for (CrossReferenceGraphSection section : sections) {
            String normalized = normalizeClinicalCode(section.name());
            if (aliasOwner.containsKey(normalized)) {
                canonicalId.put(section.id(), aliasOwner.get(normalized));
            } else {
                aliasOwner.put(normalized, section.id());
                canonicalId.put(section.id(), section.id());
            }
            if (section.xref() != 0) {
                preCanonicalXref.put(section.id(), section.xref());
            }
            slotStates.put(section.id(), slotStateFor(section, payloads.get(section.id()), canonicalId));
        }

        List<ResolvedCrossReferenceGraph.Edge> edges = new ArrayList<>();
        for (CrossReferenceGraphSection section : sections) {
            Integer xref = preCanonicalXref.get(section.id());
            if (xref == null || xref == 0) {
                continue;
            }
            int from = canonicalId.getOrDefault(section.id(), section.id());
            int to = xref;
            byte[] payload = payloads.get(section.id());
            byte[] targetPayload = payloads.get(to);
            if (payload != null && targetPayload != null && payload.length >= 8) {
                int aliasSlot = (payload[4] & 0xFF) | ((payload[5] & 0xFF) << 8);
                if (aliasSlot > 0 && aliasSlot < document.stringPool().size()) {
                    String aliasCode = document.stringPool().get(aliasSlot);
                    Integer redirected = aliasOwner.get(normalizeClinicalCode(aliasCode));
                    if (redirected != null) {
                        to = redirected;
                    }
                }
            }
            edges.add(new ResolvedCrossReferenceGraph.Edge(from, to, section.flags()));
        }

        Map<Integer, byte[]> compacted = compactAliasPayloads(payloads, canonicalId);
        reconcileCheckpointTrail(document.header().version(), sections, compacted,
                preCanonicalXref, canonicalId, slotStates, document.header().rollingSeed());
        return new ResolvedCrossReferenceGraph(document.header(), document.stringPool(), sections, edges, canonicalId);
    }

    private static SlotState slotStateFor(
            CrossReferenceGraphSection section,
            byte[] payload,
            Map<Integer, Integer> canonicalId) {
        boolean merged = !canonicalId.get(section.id()).equals(section.id());
        int marker = 0;
        if (payload != null && payload.length >= 6) {
            marker = (payload[4] & 0xFF) | ((payload[5] & 0xFF) << 8);
        }
        return new SlotState(merged, marker);
    }

    private static Map<Integer, byte[]> compactAliasPayloads(
            Map<Integer, byte[]> payloads, Map<Integer, Integer> canonicalId) {
        Map<Integer, byte[]> compacted = new HashMap<>(payloads);
        for (Map.Entry<Integer, Integer> entry : canonicalId.entrySet()) {
            if (!entry.getKey().equals(entry.getValue())) {
                compacted.remove(entry.getKey());
            }
        }
        return compacted;
    }

    private static void reconcileCheckpointTrail(
            int version,
            List<CrossReferenceGraphSection> sections,
            Map<Integer, byte[]> payloads,
            Map<Integer, Integer> preCanonicalXref,
            Map<Integer, Integer> canonicalId,
            Map<Integer, SlotState> slotStates,
            int seed) {
        if (version < 3) {
            return;
        }
        long rolling = seed & 0xFFFFFFFFL;
        for (CrossReferenceGraphSection section : sections) {
            if ((section.flags() & ROLLING_CHECKPOINT) == 0) {
                continue;
            }
            Integer legacyXref = preCanonicalXref.get(section.id());
            if (legacyXref == null || legacyXref == 0) {
                continue;
            }
            SlotState legacySlot = slotStates.get(legacyXref);
            if (legacySlot == null || !legacySlot.mergedAway()) {
                continue;
            }
            int canonicalXref = canonicalId.getOrDefault(legacyXref, legacyXref);
            byte[] trail = payloads.get(canonicalXref);
            if (trail == null || trail.length == 0) {
                continue;
            }
            int marker = legacySlot.trailMarker();
            rolling = (rolling * 0x01000193L) ^ (trail[marker] & 0xFF);
        }
    }

    private static String normalizeClinicalCode(String raw) {
        if (raw == null) {
            return "";
        }
        return raw.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "");
    }

    private record SlotState(boolean mergedAway, int trailMarker) {}
}
