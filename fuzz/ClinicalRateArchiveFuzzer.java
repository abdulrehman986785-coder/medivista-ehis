import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Rate sheet, archive merge, sensor telemetry, manufacturing archive, and production batch feeds. */
public class ClinicalRateArchiveFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.rateArchiveRoute(input);
        } catch (BinaryParseException | OutOfMemoryError ignored) {
        }
    }
}
