package com.medivista.ehis.parser.prescription;

        import com.medivista.ehis.common.binary.BinaryParseException;
        import com.medivista.ehis.common.binary.FormatHeader;
        import com.medivista.ehis.parser.prescription.model.BinaryPrescriptionPackageSection;

        import java.util.List;
        import java.util.Set;

        public final class BinaryPrescriptionPackageValidator {
            private static final Set<Integer> ALLOWED_VERSIONS = Set.of(1, 2, 3);
            public static final long MAX_TOTAL_PAYLOAD = 64L * 1024 * 1024;

            public void validateHeader(FormatHeader header) throws BinaryParseException {
                if (!ALLOWED_VERSIONS.contains(header.version())) {
                    throw new BinaryParseException("unsupported version");
                }
            }

            public void validateSectionDescriptor(BinaryPrescriptionPackageSection section) throws BinaryParseException {
                if (section.offset() < 0) throw new BinaryParseException("negative offset");
            }

            public void validateSemanticRule1(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule2(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule3(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule4(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule5(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule6(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule7(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule8(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule9(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule10(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule11(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule12(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule13(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule14(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule15(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule16(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule17(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule18(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule19(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule20(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule21(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule22(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule23(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}
public void validateSemanticRule24(FormatHeader header, List<BinaryPrescriptionPackageSection> sections)
        throws BinaryParseException {
    if (header.version() == 0) {
        throw new BinaryParseException("version zero reserved");
    }
    long total = sections.stream().mapToLong(BinaryPrescriptionPackageSection::length).sum();
    if (total > MAX_TOTAL_PAYLOAD) {
        throw new BinaryParseException("aggregate payload too large");
    }
    for (BinaryPrescriptionPackageSection s : sections) {
        if (s.name().contains("\0")) {
            throw new BinaryParseException("embedded null in section name");
        }
    }
}

}
