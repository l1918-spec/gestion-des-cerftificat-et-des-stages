package dz.estin.master.export;

import java.util.List;
import java.util.Map;

public record TabularReport(
        String title,
        String sheetName,
        Map<String, String> summary,
        List<String> headers,
        List<List<Object>> rows) {
}
