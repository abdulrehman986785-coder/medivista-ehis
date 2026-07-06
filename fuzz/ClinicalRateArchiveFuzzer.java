import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Rate sheet import timeout and archive merge memory pressure. */
public class ClinicalRateArchiveFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            if ((input[0] & 1) == 0) {
                EhispFuzzSurface.rateSheetImport(input);
            } else {
                EhispFuzzSurface.archiveMerge(input);
            }
        } catch (BinaryParseException | OutOfMemoryError ignored) {
        }
    }
}
