import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Sheet delta patches and spreadsheet formula stack evaluation. */
public class ClinicalSheetDeltaFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            if (input.length >= 4 && input[0] == 'E' && input[1] == 'F' && input[2] == 'R' && input[3] == 'M') {
                EhispFuzzSurface.formulaEvaluate(input);
            } else {
                EhispFuzzSurface.sheetDeltaApply(input);
            }
        } catch (BinaryParseException ignored) {
        }
    }
}
