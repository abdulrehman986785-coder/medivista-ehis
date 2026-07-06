import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/**
 * Route-table entropy latch, MIME notify pipeline, and unified parser facade
 * (EHMP2 archive MIME base64 and EHIS envelope routing).
 */
public class ClinicalNotifyPipelineFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.notifyPipelineRoute(input);
        } catch (BinaryParseException ignored) {
        }
    }
}
