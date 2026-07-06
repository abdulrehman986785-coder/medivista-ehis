import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Sheet delta segment copy bounds checking. */
public class ClinicalSheetDeltaFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.sheetDeltaApply(input);
        } catch (BinaryParseException | ArrayIndexOutOfBoundsException ignored) {
        }
    }
}
