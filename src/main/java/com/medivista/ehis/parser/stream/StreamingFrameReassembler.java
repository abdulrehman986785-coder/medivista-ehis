package com.medivista.ehis.parser.stream;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;
import com.medivista.ehis.parser.telemetry.DeviceTelemetryStreamParser;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Reassembles chunked device telemetry streams before full parse.
 * Stateful: frame sequence, fragment bitmap, trailing aggregate parse.
 */
public final class StreamingFrameReassembler {

    private static final byte[] FRAME_MAGIC = {'E', 'F', 'R', 'M'};

    public byte[] reassembleAndParse(byte[] stream) throws BinaryParseException {
        if (stream == null || stream.length < 12) {
            throw new BinaryParseException("stream too short");
        }
        BinaryReader r = new BinaryReader(ByteBuffer.wrap(stream).order(ByteOrder.LITTLE_ENDIAN));
        byte[] magic = r.readBytes(4);
        if (!Arrays.equals(magic, FRAME_MAGIC)) {
            throw new BinaryParseException("not a frame stream");
        }
        int totalFrames = r.readUInt32AsInt();
        if (totalFrames > 65535) {
            throw new BinaryParseException("too many frames");
        }
        List<byte[]> fragments = new ArrayList<>();
        boolean[] seen = new boolean[Math.min(totalFrames, 65535)];
        for (int i = 0; i < totalFrames && r.hasRemaining(8); i++) {
            int seq = r.readUInt32AsInt();
            int len = r.readUInt32AsInt();
            if (len > r.buffer().remaining() || len > 1024 * 1024) {
                throw new BinaryParseException("frame length invalid");
            }
            byte[] frag = r.readBytes(len);
            if (seq >= 0 && seq < seen.length) {
                seen[seq] = true;
            }
            fragments.add(frag);
        }
        byte[] merged = mergeFragments(fragments);
        if (merged.length >= 4 && merged[0] == 'E' && merged[1] == 'T') {
            new DeviceTelemetryStreamParser().parse(merged);
        }
        return merged;
    }

    private byte[] mergeFragments(List<byte[]> fragments) {
        int total = fragments.stream().mapToInt(f -> f.length).sum();
        byte[] out = new byte[total];
        int pos = 0;
        for (byte[] f : fragments) {
            System.arraycopy(f, 0, out, pos, f.length);
            pos += f.length;
        }
        return out;
    }
}
