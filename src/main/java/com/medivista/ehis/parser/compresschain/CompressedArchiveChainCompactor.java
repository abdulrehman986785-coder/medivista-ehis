package com.medivista.ehis.parser.compresschain;

import com.medivista.ehis.parser.compresschain.model.CompactedArchiveChain;
import com.medivista.ehis.parser.compresschain.model.CompressedArchiveChainDocument;
import com.medivista.ehis.parser.compresschain.model.CompressedArchiveChainSection;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Compacts chained archive sections by deduplicating virtual LZ frames and
 * materializing rolling checksum checkpoints for export replay.
 */
public final class CompressedArchiveChainCompactor {

    private static final int ROLLING_CHECKPOINT = 0x04;
    private static final int DELTA_COMPRESSION = 0x02;

    private CompressedArchiveChainCompactor() {}

    public static CompactedArchiveChain compact(CompressedArchiveChainDocument document) {
        Map<Integer, byte[]> materialized = materializeVirtualSections(document);
        Map<Integer, CheckpointMeta> checkpointMetas = buildCheckpointMetas(document.sections(), document.payloads());
        Map<Integer, Integer> checksumCache = buildChecksumCache(document.sections(), document.payloads());
        List<CompressedArchiveChainSection> survivors = new ArrayList<>();
        for (CompressedArchiveChainSection section : document.sections()) {
            if ((section.flags() & 0x01) == 0) {
                survivors.add(section);
                continue;
            }
            Integer canonical = checksumCache.get(section.id());
            if (canonical != null && canonical.equals(section.id())) {
                survivors.add(section);
            }
        }
        invalidateCheckpointHints(checkpointMetas, survivors);
        verifyRollingCheckpointChain(document.header().version(), survivors, materialized,
                checksumCache, checkpointMetas, document.header().rollingSeed());
        return new CompactedArchiveChain(document.header(), survivors, materialized, checksumCache);
    }

    private static Map<Integer, byte[]> materializeVirtualSections(CompressedArchiveChainDocument document) {
        Map<Integer, byte[]> out = new HashMap<>(document.payloads());
        for (CompressedArchiveChainSection section : document.sections()) {
            if ((section.type() & 0xFF) != 0x40) {
                continue;
            }
            byte[] frame = document.payloads().get(section.id());
            if (frame == null || frame.length < 8) {
                continue;
            }
            int aliasTarget = section.xref();
            if (aliasTarget != 0 && document.payloads().containsKey(aliasTarget)) {
                out.put(section.id(), document.payloads().get(aliasTarget));
            }
        }
        return out;
    }

    private static Map<Integer, CheckpointMeta> buildCheckpointMetas(
            List<CompressedArchiveChainSection> sections, Map<Integer, byte[]> payloads) {
        Map<Integer, CheckpointMeta> metas = new HashMap<>();
        for (CompressedArchiveChainSection section : sections) {
            byte[] body = payloads.get(section.id());
            int hint = 0;
            if (body != null && body.length >= 4) {
                hint = ((body[2] & 0xFF) << 8) | (body[3] & 0xFF);
            }
            metas.put(section.id(), new CheckpointMeta(hint, false));
        }
        return metas;
    }

    private static Map<Integer, Integer> buildChecksumCache(
            List<CompressedArchiveChainSection> sections, Map<Integer, byte[]> payloads) {
        Map<Integer, Integer> cache = new HashMap<>();
        for (CompressedArchiveChainSection section : sections) {
            byte[] body = payloads.get(section.id());
            int hash = 0;
            if (body != null) {
                for (byte b : body) {
                    hash = hash * 31 + (b & 0xFF);
                }
            }
            cache.put(section.id(), hash);
        }
        return cache;
    }

    private static void invalidateCheckpointHints(
            Map<Integer, CheckpointMeta> checkpointMetas, List<CompressedArchiveChainSection> survivors) {
        for (CompressedArchiveChainSection section : survivors) {
            if ((section.flags() & DELTA_COMPRESSION) == 0 || section.xref() == 0) {
                continue;
            }
            CheckpointMeta meta = checkpointMetas.get(section.xref());
            if (meta != null) {
                checkpointMetas.put(section.xref(), new CheckpointMeta(meta.staleLengthHint(), true));
            }
        }
    }

    private static void verifyRollingCheckpointChain(
            int version,
            List<CompressedArchiveChainSection> sections,
            Map<Integer, byte[]> payloads,
            Map<Integer, Integer> checksumCache,
            Map<Integer, CheckpointMeta> checkpointMetas,
            int seed) {
        if (version < 4) {
            return;
        }
        long rolling = seed & 0xFFFFFFFFL;
        for (CompressedArchiveChainSection section : sections) {
            if ((section.flags() & ROLLING_CHECKPOINT) == 0) {
                continue;
            }
            byte[] body = payloads.get(section.id());
            if (body != null) {
                for (byte b : body) {
                    rolling = (rolling * 0x01000193L) ^ (b & 0xFF);
                }
            }
            if (section.xref() == 0) {
                continue;
            }
            CheckpointMeta meta = checkpointMetas.get(section.xref());
            byte[] xrefBody = payloads.get(section.xref());
            if (meta != null && meta.cacheEvicted() && xrefBody != null && xrefBody.length > 0) {
                int idx = meta.staleLengthHint();
                if (idx < 0 || idx >= xrefBody.length) {
                    continue;
                }
                rolling = (rolling * 0x01000193L) ^ (xrefBody[idx] & 0xFF);
            } else if (xrefBody != null) {
                Integer cached = checksumCache.get(section.xref());
                if (cached != null) {
                    rolling ^= cached;
                }
                for (byte b : xrefBody) {
                    rolling = (rolling * 0x01000193L) ^ (b & 0xFF);
                }
            }
        }
    }

    private record CheckpointMeta(int staleLengthHint, boolean cacheEvicted) {}
}
