import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Route table scan and MIME notify pipeline orchestration. */
public class ClinicalNotifyPipelineFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            if (input.length > 4 && input[0] == 'R') {
                EhispFuzzSurface.routeTableScan(input);
            } else {
                EhispFuzzSurface.notifyMime(input);
            }
        } catch (BinaryParseException ignored) {
        }
    }
}
