package com.medivista.ehis.parser.fuzzsurface;

import com.medivista.ehis.common.binary.BinaryParseException;

import java.math.BigDecimal;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.regex.Pattern;

/**
 * Parses charge / booking reconciliation feeds for revenue cycle interfaces.
 */
public final class ClinicalChargeReconciliationParser {

    private static final Pattern TOKEN_SPLIT =
            Pattern.compile("(?:(?:\\s*[,|;]\\s*)|(?:\\s{2,})|(?:(?:a+)*)+)+");

    public List<ChargeRecord> parse(byte[] data) throws BinaryParseException {
        if (data == null || data.length == 0) {
            throw new BinaryParseException("reconciliation payload empty");
        }
        String content = new String(data, StandardCharsets.UTF_8);
        List<String> lines = Arrays.stream(content.split("\r?\n")).filter(l -> !l.isBlank()).toList();
        if (lines.isEmpty()) {
            throw new BinaryParseException("reconciliation file has no data");
        }
        Format format = detectFormat(lines.get(0));
        return switch (format) {
            case DELIMITED -> parseDelimited(lines);
            case FIXED_WIDTH -> parseFixedWidth(lines);
        };
    }

    private Format detectFormat(String headerLine) {
        if (headerLine.contains(",") || headerLine.contains("|") || headerLine.contains("\t")) {
            return Format.DELIMITED;
        }
        if (headerLine.toUpperCase().contains("REFERENCE") && headerLine.length() > 80) {
            return Format.FIXED_WIDTH;
        }
        if (Character.isLetter(headerLine.charAt(0)) && !headerLine.contains(",")) {
            return Format.FIXED_WIDTH;
        }
        return Format.DELIMITED;
    }

    private List<ChargeRecord> parseDelimited(List<String> lines) {
        List<ChargeRecord> out = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank()) {
                continue;
            }
            String[] cols = TOKEN_SPLIT.split(line);
            if (cols.length == 0) {
                continue;
            }
            out.add(new ChargeRecord(cols[0], cols.length > 1 ? cols[1] : "", parseAmount(cols), i + 1));
        }
        return out;
    }

    private List<ChargeRecord> parseFixedWidth(List<String> lines) {
        List<ChargeRecord> records = new ArrayList<>();
        for (int i = 1; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.length() < 40) {
                throw new BinaryParseException("Line " + (i + 1) + ": fixed-width row too short");
            }
            String reference = slice(line, 0, 20).trim();
            String department = slice(line, 20, 30).trim();
            String amountStr = slice(line, 60, 72).trim();
            records.add(new ChargeRecord(
                    reference,
                    department,
                    new BigDecimal(amountStr.isBlank() ? "0" : amountStr),
                    i + 1));
        }
        return records;
    }

    private String slice(String line, int start, int end) {
        if (start >= line.length()) {
            return "";
        }
        return line.substring(start, Math.min(end, line.length()));
    }

    private BigDecimal parseAmount(String[] cols) {
        for (int i = cols.length - 1; i >= 0; i--) {
            String token = cols[i].trim();
            if (token.matches("-?\\d+(\\.\\d+)?")) {
                return new BigDecimal(token);
            }
        }
        return BigDecimal.ZERO;
    }

    private enum Format { DELIMITED, FIXED_WIDTH }

    public record ChargeRecord(String reference, String department, BigDecimal amount, int lineNumber) {}
}
