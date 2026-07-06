package com.medivista.ehis.parser.compresschain.model;

import com.medivista.ehis.parser.compresschain.CompressedArchiveChainParser;

import java.util.List;
import java.util.Map;

public record CompactedArchiveChain(
        CompressedArchiveChainParser.ExtendedHeader header,
        List<CompressedArchiveChainSection> sections,
        Map<Integer, byte[]> payloads,
        Map<Integer, Integer> checksumCache) {}
