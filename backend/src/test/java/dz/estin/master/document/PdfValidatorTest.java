package dz.estin.master.document;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import dz.estin.master.common.exception.ApiException;
import dz.estin.master.config.AppProperties;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class PdfValidatorTest {

    private final PdfValidator validator = new PdfValidator(new AppProperties(
            "Africa/Algiers", null, null, null, new AppProperties.Storage("./storage", 1024), null, null, null, null,
            null));

    @Test
    void acceptsRealPdfHeaderAndComputesHash() {
        PdfValidator.ValidatedPdf pdf = validator.validateContent("attestation.pdf", bytes("%PDF-1.7\n%%EOF"));
        assertEquals(64, pdf.sha256().length());
        assertEquals("attestation.pdf", pdf.filename());
    }

    @Test
    void rejectsRenamedFiles() {
        ApiException ex = assertThrows(ApiException.class,
                () -> validator.validateContent("fake.pdf", bytes("PK\u0003\u0004not a pdf")));
        assertEquals("UNSUPPORTED_FILE_TYPE", ex.getCode());
    }

    @Test
    void rejectsActiveContent() {
        ApiException ex = assertThrows(ApiException.class,
                () -> validator.validateContent("x.pdf", bytes("%PDF-1.4 << /OpenAction << /S /JavaScript >> >>")));
        assertEquals("PDF_ACTIVE_CONTENT", ex.getCode());
    }

    @Test
    void sanitizesPathAndUnsafeCharacters() {
        assertEquals("rapport_final_.pdf", PdfValidator.sanitizeFilename("C:\\Users\\x\\rapport<final>.pdf"));
        assertEquals("document.pdf", PdfValidator.sanitizeFilename("../"));
    }

    private static byte[] bytes(String value) {
        return value.getBytes(StandardCharsets.ISO_8859_1);
    }
}
