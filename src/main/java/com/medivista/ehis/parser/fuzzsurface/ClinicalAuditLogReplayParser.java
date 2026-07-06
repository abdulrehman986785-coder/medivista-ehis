package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Parses newline-delimited JSON audit replay entries. */
public final class ClinicalAuditLogReplayParser {

    public List<String> parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length == 0) {
            throw new BinaryParseException("audit replay input empty");
        }
        String content = new String(data, StandardCharsets.UTF_8);
        List<String> lines = Arrays.stream(content.split("\r?\n")).filter(l -> !l.isBlank()).toList();
        List<String> out = new ArrayList<>();
        for (String line : lines) {
            if (line.contains("action") && line.contains("entityId")) {
                out.add(line);
            }
        }
        return out;
    }
}
