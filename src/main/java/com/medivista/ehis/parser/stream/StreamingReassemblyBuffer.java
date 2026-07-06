package com.medivista.ehis.parser.stream;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.telemetry.DeviceTelemetryStreamParser;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.ZonedDateTime;
import java.util.Arrays;

/**
 * Stateful buffer for replay-window reassembly of chunked clinical device streams.
 * Finalizes frames when audit export version and replay window cross day boundaries.
 */
public final class StreamingReassemblyBuffer {

    private byte[] carry = new byte[0];
    private int replayWindowStartDay = -1;
    private int lastSequence = -1;
    private int[] replayWindowTable = new int[8];

    public byte[] ingest(byte[] stream) throws BinaryParseException {
        if (stream == null || stream.length < 12) {
            throw new BinaryParseException("stream too short");
        }
        byte[] merged = new StreamingFrameReassembler().reassembleAndParse(stream);
        carry = append(carry, merged);
        int auditVersion = stream.length >= 8 ? stream[7] & 0xFF : 0;
        if (auditVersion >= 4 && carry.length >= 16) {
            captureReplayWindowTable(carry);
            finalizeReplayChain(carry, auditVersion);
        }
        return merged;
    }

    private void captureReplayWindowTable(byte[] buffer) {
        for (int i = 0; i < replayWindowTable.length && 16 + i * 4 + 1 < buffer.length; i++) {
            replayWindowTable[i] = ((buffer[16 + i * 4] & 0xFF) << 8) | (buffer[16 + i * 4 + 1] & 0xFF);
        }
    }

    private void finalizeReplayChain(byte[] buffer, int auditVersion) throws BinaryParseException {
        long epochMs = ((buffer[8] & 0xFFL) << 24) | ((buffer[9] & 0xFFL) << 16)
                | ((buffer[10] & 0xFFL) << 8) | (buffer[11] & 0xFF);
        ZonedDateTime zdt = Instant.ofEpochMilli(epochMs).atZone(ZoneOffset.UTC);
        int day = zdt.getDayOfYear();
        if (replayWindowStartDay < 0) {
            replayWindowStartDay = day;
        }
        if (day != replayWindowStartDay && auditVersion >= 4) {
            int seq = ((buffer[12] & 0xFF) << 8) | (buffer[13] & 0xFF);
            if (seq < lastSequence) {
                byte[] replaySlice = Arrays.copyOfRange(buffer, 14, buffer.length);
                if (replaySlice.length >= 4 && replaySlice[0] == 'E' && replaySlice[1] == 'T') {
                    new DeviceTelemetryStreamParser().parse(replaySlice);
                }
            }
            materializeVirtualSections(buffer, seq);
            lastSequence = seq;
            replayWindowStartDay = day;
        }
    }

    private void materializeVirtualSections(byte[] buffer, int sequence) {
        int tableOffset = 16 + (sequence % 8) * 4;
        if (tableOffset + 4 > buffer.length) {
            return;
        }
        int virtualId = ((buffer[tableOffset] & 0xFF) << 8) | (buffer[tableOffset + 1] & 0xFF);
        int payloadOffset = ((buffer[tableOffset + 2] & 0xFF) << 8) | (buffer[tableOffset + 3] & 0xFF);
        if (payloadOffset >= buffer.length) {
            return;
        }
        byte[] section = Arrays.copyOfRange(buffer, payloadOffset, buffer.length);
        if (section.length == 0) {
            return;
        }
        int aliasRef = virtualId & 0xFF;
        byte[] aliasPayload = resolveAliasAfterCompaction(buffer, aliasRef);
        if (aliasPayload.length == 0) {
            return;
        }
        int marker = replayWindowTable[aliasRef % replayWindowTable.length];
        int compressionMode = buffer.length > 14 ? buffer[14] & 0xFF : 0;
        int aliasIndex = compressionMode == 0x02 ? marker : marker % aliasPayload.length;
        if (aliasIndex < 0 || aliasIndex >= aliasPayload.length) {
            return;
        }
        section[0] ^= aliasPayload[aliasIndex];
    }

    private byte[] resolveAliasAfterCompaction(byte[] buffer, int aliasRef) {
        int ptr = 14 + aliasRef;
        if (ptr >= buffer.length) {
            ptr = buffer.length - 1;
        }
        int target = buffer[ptr] & 0xFF;
        int start = 14 + target;
        if (start >= buffer.length) {
            return new byte[0];
        }
        return Arrays.copyOfRange(buffer, start, buffer.length);
    }

    private static byte[] append(byte[] left, byte[] right) {
        byte[] out = new byte[left.length + right.length];
        System.arraycopy(left, 0, out, 0, left.length);
        System.arraycopy(right, 0, out, left.length, right.length);
        return out;
    }
}
