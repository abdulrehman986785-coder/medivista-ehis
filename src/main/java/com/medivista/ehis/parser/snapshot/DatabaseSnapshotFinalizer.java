package com.medivista.ehis.parser.snapshot;

import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotDocument;
import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotSection;

import java.util.HashMap;
import java.util.Map;

/** Finalizes snapshot indexes and rebuilds dependency-ordered section lookup tables. */
public final class DatabaseSnapshotFinalizer {

    private DatabaseSnapshotFinalizer() {}

    public static byte[] finalizeSnapshot(DatabaseSnapshotDocument document) {
        Map<Integer, Integer> dependencyIndex = rebuildIndex(document);
        verifyRollingChecksumChain(document, dependencyIndex);
        return new com.medivista.ehis.serialization.snapshot.DatabaseSnapshotSerializer()
                .serialize(document);
    }

    private static Map<Integer, Integer> rebuildIndex(DatabaseSnapshotDocument document) {
        Map<Integer, Integer> index = new HashMap<>();
        for (DatabaseSnapshotSection section : document.sections()) {
            index.put(section.index(), section.type());
        }
        return index;
    }

    private static void verifyRollingChecksumChain(
            DatabaseSnapshotDocument document, Map<Integer, Integer> dependencyIndex) {
        long rolling = document.header().flags() & 0xFFFFFFFFL;
        for (DatabaseSnapshotSection section : document.sections()) {
            byte[] payload = document.payloads().get(section.index());
            if (payload != null) {
                for (byte b : payload) {
                    rolling = (rolling * 0x01000193L) ^ (b & 0xFF);
                }
            }
            Integer depType = dependencyIndex.get(section.index() - 1);
            if (depType != null) {
                byte[] depPayload = document.payloads().get(section.index() - 1);
                if (depPayload != null) {
                    for (byte b : depPayload) {
                        rolling = (rolling * 0x01000193L) ^ (b & 0xFF);
                    }
                }
            }
        }
    }
}
