package dz.estin.master.document;

import dz.estin.master.common.exception.ApiException;
import dz.estin.master.config.AppProperties;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Component;
import org.springframework.web.multipart.MultipartFile;

@Component
public class PdfValidator {

    private static final byte[] PDF_MAGIC = "%PDF-".getBytes(StandardCharsets.US_ASCII);
    private static final Set<String> ALLOWED_CONTENT_TYPES = Set.of("application/pdf", "application/x-pdf");
    private static final List<byte[]> FORBIDDEN_MARKERS = List.of(
            "/JavaScript".getBytes(StandardCharsets.US_ASCII),
            "/Launch".getBytes(StandardCharsets.US_ASCII),
            "/EmbeddedFile".getBytes(StandardCharsets.US_ASCII),
            "/RichMedia".getBytes(StandardCharsets.US_ASCII));
    private static final int MAX_FILENAME_LENGTH = 150;

    private final long maxSizeBytes;

    public PdfValidator(AppProperties properties) {
        this.maxSizeBytes = properties.storage().maxFileSizeBytes();
    }

    public ValidatedPdf validate(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw ApiException.unprocessable("EMPTY_FILE", "Le fichier est vide.");
        }
        if (file.getSize() > maxSizeBytes) {
            throw new ApiException(HttpStatus.PAYLOAD_TOO_LARGE, "FILE_TOO_LARGE",
                    "Le fichier dépasse la taille maximale de %d Mo.".formatted(maxSizeBytes / (1024 * 1024)));
        }
        String filename = sanitizeFilename(file.getOriginalFilename());
        if (!filename.toLowerCase(Locale.ROOT).endsWith(".pdf")) {
            throw unsupported();
        }
        String contentType = file.getContentType();
        if (contentType != null && !ALLOWED_CONTENT_TYPES.contains(contentType.toLowerCase(Locale.ROOT))) {
            throw unsupported();
        }
        byte[] content;
        try {
            content = file.getBytes();
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
        return validateContent(filename, content);
    }

    ValidatedPdf validateContent(String filename, byte[] content) {
        if (!startsWith(content, PDF_MAGIC)) {
            throw unsupported();
        }
        for (byte[] marker : FORBIDDEN_MARKERS) {
            if (indexOf(content, marker) >= 0) {
                throw ApiException.unprocessable("PDF_ACTIVE_CONTENT",
                        "Le PDF contient du contenu actif (script, lancement ou fichier intégré) et ne peut pas être accepté.");
            }
        }
        return new ValidatedPdf(filename, content, sha256(content));
    }

    static String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) {
            return "document.pdf";
        }
        String name = original.replace('\\', '/');
        name = name.substring(name.lastIndexOf('/') + 1);
        name = name.replaceAll("[^\\p{L}\\p{N}._ -]", "_").strip();
        if (name.isEmpty() || name.equals(".pdf")) {
            return "document.pdf";
        }
        if (name.length() > MAX_FILENAME_LENGTH) {
            String extension = name.toLowerCase(Locale.ROOT).endsWith(".pdf") ? ".pdf" : "";
            name = name.substring(0, MAX_FILENAME_LENGTH - extension.length()) + extension;
        }
        return name;
    }

    private static ApiException unsupported() {
        return new ApiException(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "UNSUPPORTED_FILE_TYPE",
                "Seuls les fichiers PDF valides sont acceptés.");
    }

    private static boolean startsWith(byte[] content, byte[] prefix) {
        if (content.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (content[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }

    private static int indexOf(byte[] content, byte[] marker) {
        outer:
        for (int i = 0; i <= content.length - marker.length; i++) {
            for (int j = 0; j < marker.length; j++) {
                if (content[i + j] != marker[j]) {
                    continue outer;
                }
            }
            return i;
        }
        return -1;
    }

    private static String sha256(byte[] content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    public record ValidatedPdf(String filename, byte[] content, String sha256) {
    }
}
