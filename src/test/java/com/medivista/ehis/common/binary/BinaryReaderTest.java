package com.medivista.ehis.common.binary;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class BinaryReaderTest {

    @Test
    void readsLittleEndianValues() {
        ByteBuffer buf = ByteBuffer.allocate(8).order(ByteOrder.LITTLE_ENDIAN);
        buf.putShort((short) 0x1234);
        buf.putShort((short) 0x5678);
        buf.flip();
        BinaryReader reader = new BinaryReader(buf);
        assertEquals(0x1234, reader.readUInt16());
        assertEquals(0x5678, reader.readUInt16());
    }

    @Test
    void throwsOnOverread() {
        BinaryReader reader = new BinaryReader(ByteBuffer.wrap(new byte[2]));
        reader.readUInt16();
        assertThrows(IndexOutOfBoundsException.class, reader::readUInt16);
    }
}
