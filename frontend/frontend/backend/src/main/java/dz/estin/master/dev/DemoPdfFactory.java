package dz.estin.master.dev;

import com.lowagie.text.Document;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.pdf.PdfWriter;
import java.io.ByteArrayOutputStream;
import java.util.List;
import java.util.UUID;

final class DemoPdfFactory {

    private DemoPdfFactory() {
    }

    static byte[] create(String heading, List<String> lines) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        Document document = new Document(PageSize.A4, 56, 56, 64, 64);
        try {
            PdfWriter.getInstance(document, out);
            document.open();
            Font titleFont = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 18);
            Font textFont = FontFactory.getFont(FontFactory.HELVETICA, 11);
            Font noteFont = FontFactory.getFont(FontFactory.HELVETICA_OBLIQUE, 8);
            document.add(new Paragraph(heading, titleFont));
            document.add(new Paragraph(" ", textFont));
            for (String line : lines) {
                document.add(new Paragraph(line, textFont));
            }
            document.add(new Paragraph(" ", textFont));
            document.add(new Paragraph("Document fictif généré pour la démonstration ESTIN-Master. Réf. "
                    + UUID.randomUUID(), noteFont));
        } catch (Exception ex) {
            throw new IllegalStateException("Cannot generate demo PDF", ex);
        } finally {
            if (document.isOpen()) {
                document.close();
            }
        }
        return out.toByteArray();
    }
}
