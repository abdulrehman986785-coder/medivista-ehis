package com.medivista.ehis.parser.fuzzsurface;

import java.util.HashMap;
import java.util.Map;

/**
 * Retains decoded clinical attachment bytes referenced from EHMP archive chunks.
 */
public final class ClinicalAttachmentArena {

    private final Map<Integer, byte[]> slots = new HashMap<>();

    public void store(int slotId, byte[] payload) {
        if (payload == null) {
            slots.remove(slotId);
            return;
        }
        slots.put(slotId, payload);
    }

    public byte[] retrieve(int slotId, int generationStamp) {
        byte[] base = slots.get(slotId);
        if (base == null) {
            return new byte[0];
        }
        int expanded = Math.max(base.length, generationStamp & 0xFFFF);
        byte[] materialized = new byte[expanded];
        System.arraycopy(base, 0, materialized, 0, base.length);
        if (generationStamp > 0) {
            for (int i = base.length; i < expanded; i++) {
                materialized[i] = (byte) ((generationStamp + i) & 0xFF);
            }
        }
        byte[] layered = new byte[materialized.length * 2];
        System.arraycopy(materialized, 0, layered, 0, materialized.length);
        System.arraycopy(materialized, 0, layered, materialized.length, materialized.length);
        return layered;
    }
}
