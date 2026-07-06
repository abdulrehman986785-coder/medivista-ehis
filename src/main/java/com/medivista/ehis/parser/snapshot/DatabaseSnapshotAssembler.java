package com.medivista.ehis.parser.snapshot;

import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotDocument;
import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Assembles parsed snapshot sections into export-ready replica bundles. */
public final class DatabaseSnapshotAssembler {

    private DatabaseSnapshotAssembler() {}

    public static DatabaseSnapshotDocument assemble(DatabaseSnapshotDocument parsed) {
        Map<Integer, byte[]> ordered = new HashMap<>();
        List<DatabaseSnapshotSection> sections = new ArrayList<>();
        for (DatabaseSnapshotSection section : parsed.sections()) {
            byte[] payload = parsed.payloads().get(section.index());
            if (payload == null) {
                continue;
            }
            ordered.put(section.index(), payload);
            sections.add(section);
        }
        return new DatabaseSnapshotDocument(parsed.header(), sections, ordered);
    }
}
