package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;

/** Compact bedside sensor telemetry frame parser (fuzz-surface path). */
public final class ClinicalSensorTelemetryIngestParser {

    private static final byte[] MAGIC = {'E', 'T', 'L', 'M'};

    public void parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length < 4) {
            throw new BinaryParseException("telemetry frame empty");
        }
        BinaryReader reader = new BinaryReader(ByteBuffer.wrap(data).order(ByteOrder.LITTLE_ENDIAN));
        byte[] magic = reader.readBytes(4);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new BinaryParseException("invalid ETLM magic");
        }
        long sampleRate = reader.readUInt32();
        int channelCount = reader.readUInt32AsInt();
        for (int i = 0; i < channelCount; i++) {
            reader.readUInt32();
            int payloadLen = reader.readUInt32AsInt();
            reader.readBytes(payloadLen);
        }
    }
}
