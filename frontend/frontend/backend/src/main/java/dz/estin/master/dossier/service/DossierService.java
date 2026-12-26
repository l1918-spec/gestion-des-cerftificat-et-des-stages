package dz.estin.master.dossier.service;

import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.common.api.PageParams;
import dz.estin.master.common.exception.ApiException;
import dz.estin.master.common.util.Text;
import dz.estin.master.document.DocumentRepository;
import dz.estin.master.dossier.Certification;
import dz.estin.master.dossier.Dossier;
import dz.estin.master.dossier.DossierMapper;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.Internship;
import dz.estin.master.dossier.dto.DossierDtos.CertificationCreateRequest;
import dz.estin.master.dossier.dto.DossierDtos.CertificationUpdateRequest;
import dz.estin.master.dossier.dto.DossierDtos.DossierResponse;
import dz.estin.master.dossier.dto.DossierDtos.DossierSummary;
import dz.estin.master.dossier.dto.DossierDtos.DuplicateCheckRequest;
import dz.estin.master.dossier.dto.DossierDtos.DuplicateCheckResponse;
import dz.estin.master.dossier.dto.DossierDtos.InternshipCreateRequest;
import dz.estin.master.dossier.dto.DossierDtos.InternshipUpdateRequest;
import dz.estin.master.history.DossierAction;
import dz.estin.master.history.HistoryService;
import dz.estin.master.history.HistoryService.DossierEventResponse;
import dz.estin.master.student.Student;
import dz.estin.master.student.StudentRepository;
import jakarta.persistence.criteria.Predicate;
import java.time.Clock;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;
import org.springframework.data.domain.Page;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class DossierService {

    private static final Map<String, String> SORTABLE = Map.of(
            "updatedAt", "updatedAt",
            "createdAt", "createdAt",
            "submittedAt", "submittedAt",
            "title", "title",
            "status", "status");

    private final DossierRepository dossiers;
    private final DocumentRepository documents;
    private final StudentRepository students;
    private final DossierAccess access;
    private final QuotaService quotaService;
    private final DuplicateService duplicateService;
    private final HistoryService history;
    private final DossierMapper mapper;
    private final Clock clock;

    public DossierService(DossierRepository dossiers, DocumentRepository documents, StudentRepository students,
                          DossierAccess access, QuotaService quotaService, DuplicateService duplicateService,
                          HistoryService history, DossierMapper mapper, Clock clock) {
        this.dossiers = dossiers;
        this.documents = documents;
        this.students = students;
        this.access = access;
        this.quotaService = quotaService;
        this.duplicateService = duplicateService;
        this.history = history;
        this.mapper = mapper;
        this.clock = clock;
    }

    @Transactional
    public DossierResponse createCertification(AuthenticatedUser user, CertificationCreateRequest request) {
        Student student = students.getReferenceById(user.requireStudentId());
        quotaService.assertDraftCapacity(student.getId(), DossierType.CERTIFICATION);
        Certification certification = new Certification(student, request.title().strip());
        applyCertification(certification, request);
        return created(user, certification);
    }

    @Transactional
    public DossierResponse updateCertification(AuthenticatedUser user, UUID id, CertificationUpdateRequest request) {
        Certification certification = (Certification) access.loadOwned(user, id, DossierType.CERTIFICATION);
        access.requireStudentEditable(certification);
        if (request.title() != null) {
            certification.setTitle(requireTitle(request.title()));
        }
        setIfPresent(request.issuer(), value -> certification.setIssuer(Text.clean(value)));
        setIfPresent(request.domain(), value -> certification.setDomain(Text.clean(value)));
        setIfPresent(request.obtainedAt(), certification::setObtainedAt);
        setIfPresent(request.durationHours(), certification::setDurationHours);
        setIfPresent(request.expiresAt(), certification::setExpiresAt);
        setIfPresent(request.description(), value -> certification.setDescription(Text.clean(value)));
        return updated(user, certification);
    }

    @Transactional
    public DossierResponse createInternship(AuthenticatedUser user, InternshipCreateRequest request) {
        Student student = students.getReferenceById(user.requireStudentId());
        quotaService.assertDraftCapacity(student.getId(), DossierType.INTERNSHIP);
        Internship internship = new Internship(student, request.title().strip());
        internship.setOrganization(Text.clean(request.organization()));
        internship.setDepartment(Text.clean(request.department()));
        internship.setStartDate(request.startDate());
        internship.setEndDate(request.endDate());
        internship.setMissions(Text.clean(request.missions()));
        internship.setSkills(Text.clean(request.skills()));
        internship.setSupervisor(Text.clean(request.supervisor()));
        return created(user, internship);
    }

    @Transactional
    public DossierResponse updateInternship(AuthenticatedUser user, UUID id, InternshipUpdateRequest request) {
        Internship internship = (Internship) access.loadOwned(user, id, DossierType.INTERNSHIP);
        access.requireStudentEditable(internship);
        if (request.title() != null) {
            internship.setTitle(requireTitle(request.title()));
        }
        setIfPresent(request.organization(), value -> internship.setOrganization(Text.clean(value)));
        setIfPresent(request.department(), value -> internship.setDepartment(Text.clean(value)));
        setIfPresent(request.startDate(), internship::setStartDate);
        setIfPresent(request.endDate(), internship::setEndDate);
        setIfPresent(request.missions(), value -> internship.setMissions(Text.clean(value)));
        setIfPresent(request.skills(), value -> internship.setSkills(Text.clean(value)));
        setIfPresent(request.supervisor(), value -> internship.setSupervisor(Text.clean(value)));
        return updated(user, internship);
    }

    @Transactional(readOnly = true)
    public DossierResponse get(AuthenticatedUser user, UUID id) {
        Dossier dossier = access.loadReadable(user, id);
        return toResponse(dossier, user.isStaff());
    }

    @Transactional(readOnly = true)
    public DossierResponse getOwned(AuthenticatedUser user, UUID id, DossierType type) {
        return toResponse(access.loadOwned(user, id, type), false);
    }

    @Transactional(readOnly = true)
    public Page<DossierSummary> listMine(AuthenticatedUser user, DossierType type, DossierStatus status,
                                         Integer page, Integer pageSize, String sort, String order) {
        UUID studentId = user.requireStudentId();
        Specification<Dossier> spec = (root, query, cb) -> {
            List<Predicate> predicates = new ArrayList<>();
            predicates.add(cb.equal(root.get("student").get("id"), studentId));
            if (type != null) {
                predicates.add(cb.equal(root.get("type"), type));
            }
            if (status != null) {
                predicates.add(cb.equal(root.get("status"), status));
            }
            return cb.and(predicates.toArray(Predicate[]::new));
        };
        return dossiers.findAll(spec, PageParams.of(page, pageSize, sort, order, SORTABLE, "updatedAt"))
                .map(mapper::toSummary);
    }

    @Transactional(readOnly = true)
    public List<DossierEventResponse> history(AuthenticatedUser user, UUID id) {
        Dossier dossier = access.loadReadable(user, id);
        return history.history(dossier.getId(), user.isStaff());
    }

    @Transactional
    public void deleteDraft(AuthenticatedUser user, UUID id) {
        Dossier dossier = access.loadOwned(user, id);
        if (dossier.getStatus() != DossierStatus.DRAFT) {
            throw ApiException.conflict("DOSSIER_NOT_DELETABLE",
                    "Seuls les brouillons peuvent être supprimés. Un dossier soumis est conservé dans l'historique.");
        }
        dossier.markDeleted(clock.instant());
        history.record(dossier, DossierAction.DELETED, DossierStatus.DRAFT, null, null, user, null);
    }

    @Transactional(readOnly = true)
    public DuplicateCheckResponse checkDuplicate(AuthenticatedUser user, DuplicateCheckRequest request) {
        UUID studentId = user.requireStudentId();
        List<UUID> matches = duplicateService.exactMatches(studentId, request);
        return new DuplicateCheckResponse(!matches.isEmpty(), matches, quotaService.quota(studentId, request.type()));
    }

    DossierResponse toResponse(Dossier dossier, boolean staffView) {
        return mapper.toResponse(dossier, documents.findByDossierIdAndActiveTrueOrderByKindAsc(dossier.getId()),
                staffView);
    }

    private void applyCertification(Certification certification, CertificationCreateRequest request) {
        certification.setIssuer(Text.clean(request.issuer()));
        certification.setDomain(Text.clean(request.domain()));
        certification.setObtainedAt(request.obtainedAt());
        certification.setDurationHours(request.durationHours());
        certification.setExpiresAt(request.expiresAt());
        certification.setDescription(Text.clean(request.description()));
    }

    private DossierResponse created(AuthenticatedUser user, Dossier dossier) {
        dossier.refreshFingerprint();
        Dossier saved = dossiers.save(dossier);
        history.record(saved, DossierAction.CREATED, null, DossierStatus.DRAFT, null, user, null);
        return toResponse(saved, false);
    }

    private DossierResponse updated(AuthenticatedUser user, Dossier dossier) {
        dossier.refreshFingerprint();
        history.record(dossier, DossierAction.UPDATED, dossier.getStatus(), dossier.getStatus(), null, user, null);
        dossiers.flush();
        return toResponse(dossier, false);
    }

    private static String requireTitle(String title) {
        if (title.isBlank()) {
            throw ApiException.unprocessable("VALIDATION_ERROR", "L'intitulé ne peut pas être vide.");
        }
        return title.strip();
    }

    private static <T> void setIfPresent(T value, Consumer<T> setter) {
        if (value != null) {
            setter.accept(value);
        }
    }
}
