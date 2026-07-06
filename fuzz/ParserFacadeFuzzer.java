import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.ClinicalFuzzEntryPoints;

/** Unified parser facade via EHMP2 archive and EHIS envelope routing. */
public class ParserFacadeFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            ClinicalFuzzEntryPoints.fuzzUnified(input);
        } catch (BinaryParseException expectedInvalidInput) {
            // Rejecting malformed input is normal parser behaviour.
        }
    }
}
