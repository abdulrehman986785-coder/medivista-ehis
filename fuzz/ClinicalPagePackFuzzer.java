import com.code_intelligence.jazzer.api.FuzzedDataProvider;
import com.medivista.ehis.common.binary.BinaryParseException;
import com.medivista.ehis.parser.fuzzsurface.EhispFuzzSurface;

/** Clinical page pack and compact workbook reassembly buffer bounds. */
public class ClinicalPagePackFuzzer {
    public static void fuzzerTestOneInput(FuzzedDataProvider data) {
        byte[] input = data.consumeRemainingAsBytes();
        if (input.length == 0) {
            return;
        }
        try {
            if (input.length >= 4 && input[0] == 'E' && input[1] == 'W' && input[2] == 'R' && input[3] == 'K') {
                EhispFuzzSurface.workbookReassemble(input);
            } else {
                EhispFuzzSurface.pagePackUnpack(input);
            }
        } catch (BinaryParseException ignored) {
        }
    }
}
