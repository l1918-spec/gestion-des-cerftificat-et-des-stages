package dz.estin.master.export;

import com.lowagie.text.Document;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class PdfRenderer {

    private static final Color HEADER_BACKGROUND = new Color(0x1F, 0x3A, 0x5F);

    public byte[] render(TabularReport report) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4.rotate(), 28, 28, 32, 32);
        try {
            PdfWriter.getInstance(document, out);
            document.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 14);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 9);
            Font cellFont = FontFactory.getFont(FontFactory.HELVETICA, 7.5f);
            Font headerFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 7.5f, Color.WHITE);

            document.add(new Paragraph(report.title(), titleFont));
            for (Map.Entry<String, String> entry : report.summary().entrySet()) {
                document.add(new Paragraph(entry.getKey() + " : " + entry.getValue(), textFont));
            }
            document.add(new Paragraph(" ", textFont));

            List<String> headers = report.headers();
            PdfPTable table = new PdfPTable(headers.size());
            table.setWidthPercentage(100);
            table.setHeaderRows(1);
            for (String header : headers) {
                PdfPCell cell = new PdfPCell(new Phrase(header, headerFont));
                cell.setBackgroundColor(HEADER_BACKGROUND);
                cell.setHorizontalAlignment(Element.ALIGN_CENTER);
                cell.setPadding(4);
                table.addCell(cell);
            }
            for (List<Object> row : report.rows()) {
                for (Object value : row) {
                    PdfPCell cell = new PdfPCell(new Phrase(format(value), cellFont));
                    cell.setPadding(3);
                    table.addCell(cell);
                }
            }
            document.add(table);
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot render PDF report", ex);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return out.toByteArray();
    }

    private static String format(Object value) {
        if (value == null) {
            return "";
        }
        if (value instanceof Boolean bool) {
            return bool ? "Oui" : "Non";
        }
        return value.toString();
    }
}
