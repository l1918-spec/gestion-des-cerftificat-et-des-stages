package dz.estin.master.document;

import dz.estin.master.audit.AuditService;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.document.PdfValidator.ValidatedPdf;
import dz.estin.master.document.storage.DocumentStorage;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierMapper;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.DocumentResponse;
import dz.estin.master.dossier.service.DossierAccess;
import dz.estin.master.history.DossierAction;
import dz.estin.master.history.HistoryService;
import java.time.Clock;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionSynchronization;
import org.springframework.transaction.support.TransactionSynchronizationManager;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentService {

    private static final String PDF_CONTENT_TYPE = "application/pdf";

    private final DocumentRepository documents;
    private final DocumentStorage storage;
    private final PdfValidator validator;
    private final DossierAccess access;
    private final HistoryService history;
    private final AuditService audit;
    private final DossierMapper mapper;
    private final Clock clock;

    public DocumentService(DocumentRepository documents, DocumentStorage storage, PdfValidator validator,
                           DossierAccess access, HistoryService history, AuditService audit, DossierMapper mapper,
                           Clock clock) {
        this.documents = documents;
        this.storage = storage;
        this.validator = validator;
        this.access = access;
        this.history = history;
        this.audit = audit;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public DocumentResponse upload(AuthenticatedUser user, UUID dossierId, DossierType expectedType,
                                   DocumentKind requestedKind, MultipartFile file) {
        Dossier dossier = access.loadOwned(user, dossierId, expectedType);
        access.requireStudentEditable(dossier);
        DocumentKind kind = resolveKind(dossier.getType(), requestedKind);
        ValidatedPdf pdf = validator.validate(file);
        String storageKey = storage.store(pdf.content());
        deleteStoredFileOnRollback(storageKey);
        Instant now = clock.instant();
        documents.findByDossierIdAndKindAndActiveTrue(dossier.getId(), kind).ifPresent(previous -> {
            previous.deactivate(now);
            documents.saveAndFlush(previous);
        });
        Document document = documents.save(new Document(dossier.getId(), kind, pdf.filename(), storageKey,
                PDF_CONTENT_TYPE, pdf.content().length, pdf.sha256(), user.id()));
        history.record(dossier, DossierAction.DOCUMENT_UPLOADED, dossier.getStatus(), dossier.getStatus(),
                kind.getLabel() + " : " + pdf.filename(), user, null);
        return mapper.toDocument(document);
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> activeDocuments(UUID dossierId) {
        return documents.findByDossierIdAndActiveTrueOrderByKindAsc(dossierId).stream().map(mapper::toDocument).toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentResponse> allVersions(UUID dossierId) {
        return documents.findByDossierIdOrderByCreatedAtDesc(dossierId).stream().map(mapper::toDocument).toList();
    }

    @Transactional(readOnly = true)
    public List<DocumentKind> missingRequiredKinds(Dossier dossier) {
        List<DocumentKind> present = documents.findByDossierIdAndActiveTrueOrderByKindAsc(dossier.getId()).stream()
                .map(Document::getKind)
                .toList();
        return DocumentKind.requiredFor(dossier.getType()).stream().filter(kind -> !present.contains(kind)).toList();
    }

    @Transactional
    public DocumentContent open(AuthenticatedUser user, UUID documentId) {
        Document document = documents.findById(documentId)
                .orElseThrow(() -> ApiException.notFound("Document introuvable."));
        Dossier dossier = access.loadReadable(user, document.getDossierId());
        audit.record(user, "DOCUMENT_ACCESSED", "DOCUMENT", document.getId(), "dossier " + dossier.getId());
        return new DocumentContent(storage.load(document.getStorageKey()), document.getOriginalFilename(),
                document.getSizeBytes());
    }

    private DocumentKind resolveKind(DossierType type, DocumentKind requested) {
        List<DocumentKind> allowed = DocumentKind.requiredFor(type);
        if (requested == null) {
            if (allowed.size() == 1) {
                return allowed.get(0);
            }
            throw ApiException.unprocessable("DOCUMENT_KIND_REQUIRED",
                    "Précisez le type de pièce : " + allowed.stream().map(Enum::name).toList());
        }
        if (!allowed.contains(requested)) {
            throw ApiException.unprocessable("INVALID_DOCUMENT_KIND",
                    "Ce type de pièce ne correspond pas à ce dossier.");
        }
        return requested;
    }

    private void deleteStoredFileOnRollback(String storageKey) {
        if (TransactionSynchronizationManager.isSynchronizationActive()) {
            TransactionSynchronizationManager.registerSynchronization(new TransactionSynchronization() {
                @Override
                public void afterCompletion(int status) {
                    if (status != STATUS_COMMITTED) {
                        storage.delete(storageKey);
                    }
                }
            });
        }
    }

    public record DocumentContent(Resource resource, String filename, long size) {
    }
}
