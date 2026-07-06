package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

/**
 * Merges EHMP archive reservation / rate-sheet chunks through a shared attachment arena.
 */
public final class EhmpArchiveMergeCoordinator {

    private final ClinicalAttachmentArena arena = new ClinicalAttachmentArena();

    public void merge(byte[] archive) throws BinaryParseException {
        if (archive == null || archive.length < 12) {
            throw new BinaryParseException("archive too short");
        }
        ByteBuffer buf = ByteBuffer.wrap(archive).order(ByteOrder.BIG_ENDIAN);
        int chunkCount = buf.getShort(8) & 0xFFFF;
        int pos = 12;
        for (int i = 0; i < chunkCount && pos + 8 <= archive.length; i++) {
            int slot = buf.getInt(pos);
            int len = buf.getInt(pos + 4);
            pos += 8;
            if (len < 0 || pos + len > archive.length) {
                break;
            }
            byte[] payload = new byte[len];
            System.arraycopy(archive, pos, payload, 0, len);
            arena.store(slot, payload);
            pos += len;
            byte[] merged = arena.retrieve(slot, len ^ slot);
            if (merged.length > 0 && payload.length > 0) {
                payload[0] ^= merged[0];
            }
        }
    }
}
