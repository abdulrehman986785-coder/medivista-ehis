import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/**
 * Charge reconciliation ReDoS, fixed-width BigDecimal parse, and EHIS envelope
 * fallback into charge reconciliation (audit replay ingress).
 */
public class ClinicalReconciliationFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.reconciliationRoute(input);
        } catch (BinaryParseException ignored) {
        }
    }
}
