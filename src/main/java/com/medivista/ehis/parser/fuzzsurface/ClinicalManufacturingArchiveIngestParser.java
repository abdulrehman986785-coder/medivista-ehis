package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Manufacturing lot archive sections (EMFG wire layout). */
public final class ClinicalManufacturingArchiveIngestParser {

    private static final byte[] MAGIC = {'E', 'M', 'F', 'G'};

    public List<ArchiveSection> parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 12) {
            throw new BinaryParseException("manufacturing archive too short");
        }
        BinaryReader reader = new BinaryReader(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN));
        byte[] magic = reader.readBytes(4);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new BinaryParseException("invalid EMFG magic");
        }
        int version = reader.readUInt16();
        int sectionCount = reader.readUInt16();
        if (version == 0) {
            throw new BinaryParseException("unsupported EMFG version");
        }
        List<ArchiveSection> sections = new ArrayList<>();
        for (int i = 0; i < sectionCount; i++) {
            int type = reader.readUInt32AsInt();
            int offset = reader.readUInt32AsInt();
            int length = reader.readUInt32AsInt();
            sections.add(new ArchiveSection(type, offset, length));
        }
        long trailerCrc = reader.readUInt32();
        for (ArchiveSection section : sections) {
            reader.seek(section.offset());
            reader.readBytes(section.length());
        }
        return sections;
    }

    public record ArchiveSection(int type, int offset, int length) {}
}
