import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Charge reconciliation tokenization (regex-heavy delimited parsing). */
public class ClinicalReconciliationFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.chargeReconciliation(input);
        } catch (BinaryParseException ignored) {
        }
    }
}
