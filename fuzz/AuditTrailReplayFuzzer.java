import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Audit trail replay and locum RFQ import complexity surfaces. */
public class AuditTrailReplayFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.auditTrailReplay(input);
            EhispFuzzSurface.talentRfqImport(input);
        } catch (BinaryParseException ignored) {
        }
    }
}
