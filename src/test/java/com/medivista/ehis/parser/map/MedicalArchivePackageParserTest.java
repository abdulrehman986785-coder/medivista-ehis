package com.medivista.ehis.parser.map;

import com.medivista.ehis.common.binary.BinaryParseException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertThrows;

class MedicalArchivePackageParserTest {

    @Test
    void rejectsTruncatedInput() {
        MedicalArchivePackageParser parser = new MedicalArchivePackageParser();
        assertThrows(BinaryParseException.class, () -> parser.parse(new byte[4]));
    }
}
