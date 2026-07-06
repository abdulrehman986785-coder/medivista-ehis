package com.medivista.ehis.parser.crossref;

import com.medivista.ehis.parser.crossref.model.CrossReferenceGraphIndex;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** Serializes resolved graph indexes for downstream clinical data exchange feeds. */
public final class CrossReferenceGraphSerializer {

    private CrossReferenceGraphSerializer() {}

    public static byte[] serialize(CrossReferenceGraphIndex index) {
        int edgeCount = index.adjacency().values().stream().mapToInt(List::size).sum();
        ByteBuffer buf = ByteBuffer.allocate(16 + edgeCount * 12).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(index.header().sectionCount());
        buf.putInt(index.header().rollingSeed());
        buf.putInt(index.adjacency().size());
        buf.putInt(edgeCount);
        index.adjacency().forEach((from, targets) -> {
            for (Integer to : targets) {
                buf.putInt(from);
                buf.putInt(to);
                String label = index.labels().getOrDefault(to, "");
                byte[] bytes = label.getBytes(StandardCharsets.UTF_8);
                buf.putInt(bytes.length);
            }
        });
        return buf.array();
    }
}
