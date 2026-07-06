package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.common.binary.BinaryReader;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Production batch import for sterile supplies tracking. */
public final class ClinicalProductionBatchIngestParser {

    private static final byte[] MAGIC = {'E', 'B', 'C', 'H'};

    public List<BatchLine> parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length == 0) {
            throw new BinaryParseException("batch payload empty");
        }
        if (data.length >= 4 && data[0] == 'E' && data[1] == 'B' && data[2] == 'C' && data[3] == 'H') {
            return parseBinary(data);
        }
        return parseDelimited(new String(data, StandardCharsets.UTF_8));
    }

    private List<BatchLine> parseBinary(byte[] data) throws BinaryParseException {
        BinaryReader reader = new BinaryReader(ByteBuffer.wrap(data).order(ByteOrder.BIG_ENDIAN));
        byte[] magic = reader.readBytes(4);
        if (!Arrays.equals(magic, MAGIC)) {
            throw new BinaryParseException("invalid EBCH magic");
        }
        int recordCount = reader.readUInt32AsInt();
        List<BatchLine> lines = new ArrayList<>();
        for (int i = 0; i < recordCount; i++) {
            int skuLen = reader.readUInt8();
            String sku = new String(reader.readBytes(skuLen), StandardCharsets.UTF_8);
            int qty = reader.readUInt32AsInt();
            String lotCode = readAscii(reader, 24);
            lines.add(new BatchLine(sku, qty, lotCode, i + 1));
        }
        return lines;
    }

    private List<BatchLine> parseDelimited(String content) throws BinaryParseException {
        String[] rows = content.split("\r?\n");
        List<BatchLine> lines = new ArrayList<>();
        for (int i = 0; i < rows.length; i++) {
            if (rows[i].isBlank()) {
                continue;
            }
            String[] cols = rows[i].split(",");
            lines.add(new BatchLine(
                    cols.length > 0 ? cols[0] : "",
                    cols.length > 1 ? Integer.parseInt(cols[1].trim()) : 0,
                    cols.length > 2 ? cols[2] : "",
                    i + 1));
        }
        return lines;
    }

    private static String readAscii(BinaryReader reader, int len) {
        return new String(reader.readBytes(len), StandardCharsets.US_ASCII);
    }

    public record BatchLine(String sku, int quantity, String lotCode, int lineNumber) {}
}
