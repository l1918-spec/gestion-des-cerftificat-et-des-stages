package dz.estin.master.admin;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import org.junit.jupiter.api.Test;

class CsvLineTest {

    @Test
    void splitsOnSeparator() {
        assertEquals(List.of("a", "b", "", "d"), CsvLine.parse("a;b;;d", ';'));
    }

    @Test
    void keepsSeparatorsAndEscapedQuotesInsideQuotedValues() {
        assertEquals(List.of("Ait Ali, Riad", "dit \"Ri\"", "x"),
                CsvLine.parse("\"Ait Ali, Riad\",\"dit \"\"Ri\"\"\",x", ','));
    }
}
