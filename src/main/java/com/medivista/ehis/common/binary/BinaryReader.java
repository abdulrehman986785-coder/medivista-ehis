package com.medivista.ehis.common.binary;

import java.nio.ByteBuffer;

/**
 * Bounds-checked little-endian binary reader shared by all clinical package parsers.
 */
public final class BinaryReader {

    private final ByteBuffer buffer;

    public BinaryReader(ByteBuffer buffer) {
        this.buffer = buffer;
    }

    public ByteBuffer buffer() {
        return buffer;
    }

    public int position() {
        return buffer.position();
    }

    public void seek(int absolute) {
        if (absolute < 0 || absolute > buffer.limit()) {
            throw new IndexOutOfBoundsException("seek out of range: " + absolute);
        }
        buffer.position(absolute);
    }

    public void skip(int count) {
        requireRemaining(count);
        buffer.position(buffer.position() + count);
    }

    public boolean hasRemaining(int count) {
        return buffer.remaining() >= count;
    }

    public byte readInt8() {
        requireRemaining(1);
        return buffer.get();
    }

    public int readUInt8() {
        return readInt8() & 0xFF;
    }

    public short readInt16() {
        requireRemaining(2);
        return buffer.getShort();
    }

    public int readUInt16() {
        return readInt16() & 0xFFFF;
    }

    public int readInt32() {
        requireRemaining(4);
        return buffer.getInt();
    }

    public long readUInt32() {
        return readInt32() & 0xFFFFFFFFL;
    }

    public int readUInt32AsInt() {
        long value = readUInt32();
        if (value > Integer.MAX_VALUE) {
            throw new IndexOutOfBoundsException("uint32 exceeds int range: " + value);
        }
        return (int) value;
    }

    public long readInt64() {
        requireRemaining(8);
        return buffer.getLong();
    }

    public long readUInt64() {
        return readInt64();
    }

    public byte[] readBytes(int length) {
        if (length < 0) {
            throw new IllegalArgumentException("negative length");
        }
        requireRemaining(length);
        byte[] out = new byte[length];
        buffer.get(out);
        return out;
    }

    private void requireRemaining(int count) {
        if (!hasRemaining(count)) {
            throw new IndexOutOfBoundsException(
                    "need " + count + " bytes at pos " + buffer.position() + " limit " + buffer.limit());
        }
    }
}
