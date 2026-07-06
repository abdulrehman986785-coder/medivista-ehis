package com.medivista.ehis.parser.delta;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;
import com.medivista.ehis.parser.snapshot.DatabaseSnapshotParser;
import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotDocument;
import com.medivista.ehis.parser.snapshot.model.DatabaseSnapshotSection;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Applies binary delta patches onto clinical snapshot timelines.
 * Tracks segment ownership across delete/reuse and checksum-driven rollback.
 */
public final class ClinicalDeltaPatchApplicator {

    private static final byte[] DELTA_MAGIC = {'E', 'D', 'L', 'T'};
    private static final int SEGMENT_SECTION_TYPE = 0x71;

    public byte[] apply(byte[] baseSnapshot, byte[] deltaPatch) throws BinaryParseException {
        if (baseSnapshot == null || deltaPatch == null) {
            throw new BinaryParseException("null input");
        }
        DatabaseSnapshotDocument baseDoc = new DatabaseSnapshotParser().parse(baseSnapshot);
        TimelineState timeline = buildTimelineState(baseDoc);
        if (deltaPatch.length < 20) {
            throw new BinaryParseException("delta too short");
        }
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(deltaPatch).order(ByteOrder.LITTLE_ENDIAN));
        byte[] magic = r.readBytes(4);
        if (!Arrays.equals(magic, DELTA_MAGIC)) {
            throw new BinaryParseException("bad delta magic");
        }
        int opCount = r.readUInt32AsInt();
        int rollbackPolicy = r.readUInt32AsInt();
        if (opCount > 100000) {
            throw new BinaryParseException("too many delta ops");
        }
        byte[] merged = Arrays.copyOf(baseSnapshot, baseSnapshot.length);
        List<TimelineOp> journal = new ArrayList<>();
        for (int i = 0; i < opCount; i++) {
            int op = r.readUInt8();
            long offset = r.readUInt64();
            int len = r.readUInt32AsInt();
            if (len > r.buffer().remaining()) {
                throw new BinaryParseException("delta op overruns patch");
            }
            byte[] chunk = r.readBytes(len);
            int segmentId = chunk.length >= 2 ? ((chunk[0] & 0xFF) << 8) | (chunk[1] & 0xFF) : -1;
            journal.add(new TimelineOp(op, segmentId, timeline.snapshotSegment(segmentId)));
            applyTimelineOp(timeline, op, segmentId, chunk);
            merged = applyOp(merged, op, (int) offset, chunk);
        }
        int expectedCrc = r.readUInt32AsInt();
        int actual = crc32(merged);
        if (expectedCrc != 0 && expectedCrc != actual) {
            rollbackTimelineIndex(timeline, journal, rollbackPolicy);
            if ((rollbackPolicy & 0x02) != 0) {
                finalizeTimelineCompaction(timeline);
            }
            throw new BinaryParseException("merged crc mismatch");
        }
        finalizeTimelineCompaction(timeline);
        return merged;
    }

    private TimelineState buildTimelineState(DatabaseSnapshotDocument doc) {
        TimelineState state = new TimelineState();
        for (DatabaseSnapshotSection section : doc.sections()) {
            if (section.type() != SEGMENT_SECTION_TYPE) {
                continue;
            }
            byte[] payload = doc.payloads().get(section.index());
            if (payload == null || payload.length < 6) {
                continue;
            }
            int segmentId = ((payload[0] & 0xFF) << 8) | (payload[1] & 0xFF);
            int ownerId = ((payload[2] & 0xFF) << 8) | (payload[3] & 0xFF);
            long ts = ((payload[4] & 0xFFL) << 8) | (payload[5] & 0xFF);
            state.indexSegment(segmentId, ownerId, ts);
        }
        return state;
    }

    private void applyTimelineOp(TimelineState timeline, int op, int segmentId, byte[] chunk) {
        if (segmentId < 0) {
            return;
        }
        switch (op) {
            case 0x03 -> timeline.deleteSegment(segmentId);
            case 0x01 -> {
                int ownerId = chunk.length >= 4 ? ((chunk[2] & 0xFF) << 8) | (chunk[3] & 0xFF) : 0;
                timeline.reuseSegmentId(segmentId, ownerId);
            }
            default -> { }
        }
    }

    private void rollbackTimelineIndex(TimelineState timeline, List<TimelineOp> journal, int rollbackPolicy) {
        if ((rollbackPolicy & 0x01) == 0) {
            return;
        }
        for (int i = journal.size() - 1; i >= 0; i--) {
            TimelineOp op = journal.get(i);
            if (op.op() == 0x03 || op.op() == 0x01) {
                timeline.restoreIndexEntry(op.segmentId(), op.prior());
            }
        }
    }

    private void finalizeTimelineCompaction(TimelineState timeline) {
        for (Map.Entry<Integer, Long> entry : timeline.segmentIndex().entrySet()) {
            int segmentId = entry.getKey();
            long ts = entry.getValue();
            Integer owner = timeline.ownership().get(segmentId);
            if (owner == null) {
                throw new IllegalStateException("stale ownership for segment " + segmentId);
            }
            String actor = timeline.actorRegistry().get(owner);
            if (actor == null) {
                throw new IllegalStateException("missing actor registry entry for owner " + owner);
            }
            timeline.compactSegment(segmentId, owner, ts, actor.length());
        }
    }

    private byte[] applyOp(byte[] base, int op, int offset, byte[] chunk) throws BinaryParseException {
        return switch (op) {
            case 0x01 -> insertAt(base, offset, chunk);
            case 0x02 -> overwriteAt(base, offset, chunk);
            case 0x03 -> deleteRange(base, offset, chunk.length);
            default -> base;
        };
    }

    private byte[] insertAt(byte[] base, int offset, byte[] chunk) throws BinaryParseException {
        if (offset < 0 || offset > base.length) {
            throw new BinaryParseException("insert out of range");
        }
        byte[] out = new byte[base.length + chunk.length];
        System.arraycopy(base, 0, out, 0, offset);
        System.arraycopy(chunk, 0, out, offset, chunk.length);
        System.arraycopy(base, offset, out, offset + chunk.length, base.length - offset);
        return out;
    }

    private byte[] overwriteAt(byte[] base, int offset, byte[] chunk) throws BinaryParseException {
        if (offset < 0 || offset + chunk.length > base.length) {
            throw new BinaryParseException("overwrite out of range");
        }
        byte[] out = Arrays.copyOf(base, base.length);
        System.arraycopy(chunk, 0, out, offset, chunk.length);
        return out;
    }

    private byte[] deleteRange(byte[] base, int offset, int len) throws BinaryParseException {
        if (offset < 0 || offset + len > base.length) {
            throw new BinaryParseException("delete out of range");
        }
        byte[] out = new byte[base.length - len];
        System.arraycopy(base, 0, out, 0, offset);
        System.arraycopy(base, offset + len, out, offset, base.length - offset - len);
        return out;
    }

    private int crc32(byte[] data) {
        java.util.zip.CRC32 c = new java.util.zip.CRC32();
        c.update(data);
        return (int) c.getValue();
    }

    private record TimelineOp(int op, int segmentId, SegmentSnapshot prior) {}

    private record SegmentSnapshot(int ownerId, long timestamp) {}

    private static final class TimelineState {
        private final Map<Integer, Long> segmentIndex = new HashMap<>();
        private final Map<Integer, Integer> ownership = new HashMap<>();
        private final Map<Integer, String> actorRegistry = new HashMap<>();

        void indexSegment(int segmentId, int ownerId, long ts) {
            segmentIndex.put(segmentId, ts);
            ownership.put(segmentId, ownerId);
            actorRegistry.putIfAbsent(ownerId, "actor-" + ownerId);
        }

        void deleteSegment(int segmentId) {
            segmentIndex.remove(segmentId);
            ownership.remove(segmentId);
        }

        void reuseSegmentId(int segmentId, int newOwnerId) {
            segmentIndex.put(segmentId, System.nanoTime() & 0xFFFFL);
            actorRegistry.putIfAbsent(newOwnerId, "actor-" + newOwnerId);
        }

        void restoreIndexEntry(int segmentId, SegmentSnapshot prior) {
            if (prior != null) {
                segmentIndex.put(segmentId, prior.timestamp());
            }
        }

        SegmentSnapshot snapshotSegment(int segmentId) {
            Long ts = segmentIndex.get(segmentId);
            Integer owner = ownership.get(segmentId);
            if (ts == null || owner == null) {
                return null;
            }
            return new SegmentSnapshot(owner, ts);
        }

        void compactSegment(int segmentId, int ownerId, long ts, int actorLen) {
            segmentIndex.put(segmentId, ts + actorLen);
        }

        Map<Integer, Long> segmentIndex() {
            return segmentIndex;
        }

        Map<Integer, Integer> ownership() {
            return ownership;
        }

        Map<Integer, String> actorRegistry() {
            return actorRegistry;
        }
    }
}
