package com.medivista.ehis.serialization.prescription;

import com.medivista.ehis.common.binary.ChecksumVerifier;
import com.medivista.ehis.common.binary.FormatHeader;
import com.medivista.ehis.parser.prescription.model.BinaryPrescriptionPackageDocument;
import com.medivista.ehis.parser.prescription.model.BinaryPrescriptionPackageSection;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class BinaryPrescriptionPackageSerializer {
            private final ChecksumVerifier checksumVerifier = new ChecksumVerifier();

            public byte[] serialize(BinaryPrescriptionPackageDocument document) {
                List<BinaryPrescriptionPackageSection> sections = document.sections();
                int tableSize = sections.stream().mapToInt(s -> 16 + s.name().length()
                        + sectionTablePadding(s.name().length())).sum();
                int payloadSize = document.payloads().values().stream().mapToInt(b -> b.length).sum();
                ByteBuffer buf = ByteBuffer.allocate(32 + tableSize + payloadSize + 4).order(ByteOrder.LITTLE_ENDIAN);
                FormatHeader h = document.header();
                buf.put(h.magic());
                buf.putShort((short) h.version());
                buf.putShort((short) h.flags());
                buf.putLong(h.createdEpoch());
                buf.putInt(h.sectionCount());
                buf.putInt(0);
                buf.putInt(h.reserved());
                buf.putInt((int) h.payloadLength());
                for (BinaryPrescriptionPackageSection s : sections) {
                    buf.putShort((short) s.type());
                    buf.putShort((short) s.encoding());
                    buf.putLong(s.offset());
                    buf.putInt(s.length());
                    byte[] name = s.name().getBytes(StandardCharsets.UTF_8);
                    buf.putShort((short) name.length);
                    buf.put(name);
                    int pad = sectionTablePadding(name.length);
                    for (int p = 0; p < pad; p++) buf.put((byte) 0);
                }
                for (byte[] p : document.payloads().values()) buf.put(p);
                int crc = checksumVerifier.crc32Payloads(document.payloads().values());
                buf.putInt(crc);
                byte[] out = new byte[buf.position()];
                buf.flip();
                buf.get(out);
                return out;
            }

    private int sectionTablePadding(int nameLen) {
        return (4 - (nameLen % 4)) % 4;
    }
}
