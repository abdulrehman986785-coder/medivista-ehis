package com.medivista.ehis.parser.compresschain;

import com.medivista.ehis.parser.compresschain.model.CompactedArchiveChain;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

public final class CompressedArchiveChainSerializer {

    private CompressedArchiveChainSerializer() {}

    public static byte[] serialize(CompactedArchiveChain chain) {
        ByteBuffer buf = ByteBuffer.allocate(32 + chain.sections().size() * 8).order(ByteOrder.LITTLE_ENDIAN);
        buf.putInt(chain.header().sectionCount());
        buf.putInt(chain.header().rollingSeed());
        buf.putInt(chain.checksumCache().size());
        buf.putInt(chain.payloads().size());
        chain.sections().forEach(s -> {
            buf.putInt(s.id());
            buf.putInt(s.xref());
        });
        return buf.array();
    }
}
