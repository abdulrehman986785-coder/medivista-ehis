package com.medivista.ehis.parser.clinicaltext;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;

import java.nio.ByteOrder;
import java.util.Map;
import java.util.function.ToIntFunction;

/**
 * Shared multi-pass auxiliary decode runner for basic EH* package parsers.
 */
public final class BasicParserDecodePipeline {

    @FunctionalInterface
    public interface AuxiliaryPass<S> {
        void accept(S section, byte[] payload) throws BinaryParseException;
    }

    private BasicParserDecodePipeline() {}

    @SafeVarargs
    public static <S> void run(
            Iterable<S> sections,
            Map<Integer, byte[]> payloads,
            ToIntFunction<S> indexFn,
            ToIntFunction<S> typeFn,
            AuxiliaryPass<S>... auxiliaryPasses) throws BinaryParseException {
        for (S section : sections) {
            int idx = indexFn.applyAsInt(section);
            byte[] payload = payloads.get(idx);
            for (AuxiliaryPass<S> pass : auxiliaryPasses) {
                if (pass != null) {
                    pass.accept(section, payload);
                }
            }
            int sectionType = typeFn.applyAsInt(section);
            if (sectionType >= 6 && sectionType <= 9) {
                EmbeddedClinicalDecoder.decodeSection(sectionType, payload);
            }
            if (payload != null && payload.length >= 4) {
                scanExtensionBlocks(payload, 3);
            }
        }
    }

    private static void scanExtensionBlocks(byte[] payload, int maxDepth) throws BinaryParseException {
        if (payload == null || payload.length < 4 || maxDepth <= 0) return;
        BinaryReader r = new BinaryReader(java.nio.ByteBuffer.wrap(payload).order(ByteOrder.LITTLE_ENDIAN));
        while (r.hasRemaining(4)) {
            int tag = r.readUInt16();
            int len = r.readUInt16();
            if (len > r.buffer().remaining()) break;
            byte[] inner = r.readBytes(len);
            if ((tag & 0x8000) != 0) scanExtensionBlocks(inner, maxDepth - 1);
        }
    }
}
