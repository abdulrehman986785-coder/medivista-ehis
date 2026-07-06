import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.ClinicalFuzzEntryPoints;

/** Audit log replay with envelope fallback into charge reconciliation. */
public class AuditLogReplayFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            ClinicalFuzzEntryPoints.fuzzAuditReplay(input);
        } catch (BinaryParseException expectedInvalidInput) {
            // Rejecting malformed input is normal parser behaviour.
        }
    }
}
