package dz.estin.master.document;

import dz.estin.master.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "documents")
public class Document extends BaseEntity {

    @Column(name = "dossier_id", nullable = false, updatable = false)
    private UUID dossierId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40, updatable = false)
    private DocumentKind kind;

    @Column(name = "original_filename", nullable = false, length = 200)
    private String originalFilename;

    @Column(name = "storage_key", nullable = false, unique = true, length = 300, updatable = false)
    private String storageKey;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    @Column(nullable = false, length = 64)
    private String sha256;

    @Column(name = "uploaded_by", nullable = false)
    private UUID uploadedBy;

    @Column(nullable = false)
    private boolean active;

    @Column(name = "replaced_at")
    private Instant replacedAt;

    protected Document() {
    }

    public Document(UUID dossierId, DocumentKind kind, String originalFilename, String storageKey,
                    String contentType, long sizeBytes, String sha256, UUID uploadedBy) {
        this.dossierId = dossierId;
        this.kind = kind;
        this.originalFilename = originalFilename;
        this.storageKey = storageKey;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
        this.sha256 = sha256;
        this.uploadedBy = uploadedBy;
        this.active = true;
    }

    public void deactivate(Instant now) {
        active = false;
        replacedAt = now;
    }

    public UUID getDossierId() {
        return dossierId;
    }

    public DocumentKind getKind() {
        return kind;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }

    public String getStorageKey() {
        return storageKey;
    }

    public String getContentType() {
        return contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public String getSha256() {
        return sha256;
    }

    public UUID getUploadedBy() {
        return uploadedBy;
    }

    public boolean isActive() {
        return active;
    }

    public Instant getReplacedAt() {
        return replacedAt;
    }
}
