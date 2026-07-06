import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** SPKG XML archive DOM normalization depth. */
public class ClinicalXmlArchiveFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            EhispFuzzSurface.spkgXmlArchive(input);
        } catch (BinaryParseException | StackOverflowError ignored) {
        }
    }
}
