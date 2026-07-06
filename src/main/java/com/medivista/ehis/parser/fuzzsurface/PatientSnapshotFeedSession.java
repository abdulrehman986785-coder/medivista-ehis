package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/**
 * Ingests binary patient snapshot sync frames for catalog lane reconciliation.
 */
public final class PatientSnapshotFeedSession {

    private static final byte[] MAGIC = {'E', 'S', 'N', 'P'};

    private final ProgramSnapshotArchiveDecoder snapshotDecoder = new ProgramSnapshotArchiveDecoder();
    private byte[] retainedCatalogLane;
    private int retainedCatalogOffset;

    public void ingestFrame(byte[] frame) throws BinaryParseException {
        if (frame == null || frame.length < 16) {
            throw new BinaryParseException("frame too short");
        }
        for (int i = 0; i < MAGIC.length; i++) {
            if (frame[i] != MAGIC[i]) {
                throw new BinaryParseException("not an ESNP frame");
            }
        }
        ByteBuffer header = ByteBuffer.wrap(frame).order(ByteOrder.BIG_ENDIAN);
        header.position(8);
        int sectionType = header.get() & 0xFF;
        retainedCatalogOffset = header.getInt();
        if (sectionType == 0x02 && frame.length > 16) {
            hydrateSnapshot(Arrays.copyOfRange(frame, 16, frame.length));
        }
        finalizeRetainedCatalogLane();
    }

    private void hydrateSnapshot(byte[] payload) {
        snapshotDecoder.decode(payload);
        retainedCatalogLane = snapshotDecoder.bufferView();
    }

    private void finalizeRetainedCatalogLane() {
        if (retainedCatalogLane == null || retainedCatalogLane.length == 0) {
            return;
        }
        int read = retainedCatalogLane[retainedCatalogOffset];
        if (read == 0x7A) {
            retainedCatalogLane = null;
        }
    }
}
