import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Patient snapshot feed ingestion (stale catalog lane after buffer reassign). */
public class PatientSnapshotFeedFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.patientSnapshotFeed(input);
        } catch (BinaryParseException | ArrayIndexOutOfBoundsException ignored) {
        }
    }
}
