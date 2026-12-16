package dz.estin.master.dev;

import dz.estin.master.auth.AccountStatus;
import dz.estin.master.auth.AuthenticatedUser;
import dz.estin.master.auth.Role;
import dz.estin.master.auth.UserAccount;
import dz.estin.master.auth.UserAccountRepository;
import dz.estin.master.document.DocumentKind;
import dz.estin.master.document.DocumentService;
import dz.estin.master.dossier.DossierRepository;
import dz.estin.master.dossier.DossierStatus;
import dz.estin.master.dossier.DossierType;
import dz.estin.master.dossier.dto.DossierDtos.CertificationCreateRequest;
import dz.estin.master.dossier.dto.DossierDtos.InternshipCreateRequest;
import dz.estin.master.dossier.service.DossierService;
import dz.estin.master.dossier.service.ReviewService;
import dz.estin.master.dossier.service.SubmissionService;
import dz.estin.master.student.Student;
import dz.estin.master.student.StudentRepository;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.util.EnumSet;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Profile;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.support.TransactionTemplate;

@Component
@Profile("dev")
@ConditionalOnProperty(name = "app.demo.enabled", havingValue = "true", matchIfMissing = true)
@Order(10)
public class DemoDataRunner implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(DemoDataRunner.class);
    private static final String DEMO_PASSWORD = "Estin2026dev";
    private static final String REVIEWER_EMAIL = "examinateur.demo@estin.dz";

    private final UserAccountRepository users;
    private final StudentRepository students;
    private final DossierRepository dossiers;
    private final DossierService dossierService;
    private final DocumentService documentService;
    private final SubmissionService submissionService;
    private final ReviewService reviewService;
    private final PasswordEncoder passwordEncoder;
    private final TransactionTemplate transactionTemplate;
    private final Clock clock;

    public DemoDataRunner(UserAccountRepository users, StudentRepository students, DossierRepository dossiers,
                          DossierService dossierService, DocumentService documentService,
                          SubmissionService submissionService, ReviewService reviewService,
                          PasswordEncoder passwordEncoder, TransactionTemplate transactionTemplate, Clock clock) {
        this.users = users;
        this.students = students;
        this.dossiers = dossiers;
        this.dossierService = dossierService;
        this.documentService = documentService;
        this.submissionService = submissionService;
        this.reviewService = reviewService;
        this.passwordEncoder = passwordEncoder;
        this.transactionTemplate = transactionTemplate;
        this.clock = clock;
    }

    @Override
    public void run(ApplicationArguments args) {
        UserAccount reviewerAccount = users.findByEmailIgnoreCase(REVIEWER_EMAIL).orElse(null);
        if (reviewerAccount == null) {
            return;
        }
        AuthenticatedUser reviewer = new AuthenticatedUser(reviewerAccount.getId(), reviewerAccount.getEmail(),
                reviewerAccount.getRole(), null);
        LocalDate today = LocalDate.now(clock);

        withStudent("etudiant.demo@estin.dz", student -> {
            approve(reviewer, certification(student, "Cisco CCNA Security", "Cisco", "Réseaux et sécurité", today.minusMonths(10)));
            approve(reviewer, certification(student, "AWS Certified Cloud Practitioner", "Amazon Web Services", "Cloud", today.minusMonths(7)));
            approve(reviewer, internship(student, "Audit de sécurité du réseau interne", "Sonatrach", today.minusMonths(14)));
            certification(student, "CompTIA Security+", "CompTIA", "Cybersécurité", today.minusMonths(1));
            reviewService.startReview(reviewer,
                    internship(student, "Développement d'une API de supervision", "Mobilis", today.minusMonths(3)));
        });

        withStudent("sara.demo@estin.dz", student -> {
            approve(reviewer, certification(student, "TensorFlow Developer Certificate", "Google", "Intelligence artificielle", today.minusMonths(9)));
            approve(reviewer, certification(student, "Microsoft Azure AI Fundamentals", "Microsoft", "Intelligence artificielle", today.minusMonths(5)));
            approve(reviewer, internship(student, "Vision par ordinateur pour le contrôle qualité", "Condor Electronics", today.minusMonths(15)));
            approve(reviewer, internship(student, "Chatbot de support client", "Djezzy", today.minusMonths(4)));
        });

        withStudent("yacine.demo@estin.dz", student -> {
            approve(reviewer, certification(student, "Certified Ethical Hacker", "EC-Council", "Sécurité offensive", today.minusMonths(6)));
            reviewService.decide(reviewer,
                    internship(student, "Mise en place d'un SOC", "Algérie Télécom", today.minusMonths(2)),
                    DossierStatus.NEEDS_COMPLETION, "La convention de stage n'est pas signée par l'organisme d'accueil.");
            reviewService.decide(reviewer,
                    certification(student, "Introduction à la cybersécurité", "Plateforme en ligne", "Cybersécurité", today.minusMonths(8)),
                    DossierStatus.REJECTED, "Attestation de suivi en ligne, pas une certification reconnue.");
        });

        withStudent("nour.demo@estin.dz", student -> dossierService.createCertification(student,
                new CertificationCreateRequest("Oracle Database SQL Certified Associate", "Oracle",
                        "Bases de données", null, null, null, null)));

        withStudent("riad.demo@estin.dz", student -> { });

        log.info("Demo data ready");
    }

    private void withStudent(String email, DemoScenario scenario) {
        AuthenticatedUser student = ensureStudentAccount(email);
        if (student == null) {
            return;
        }
        long existing = dossiers.countByStudent_IdAndTypeAndStatusIn(student.studentId(), DossierType.CERTIFICATION,
                EnumSet.allOf(DossierStatus.class))
                + dossiers.countByStudent_IdAndTypeAndStatusIn(student.studentId(), DossierType.INTERNSHIP,
                EnumSet.allOf(DossierStatus.class));
        if (existing > 0) {
            return;
        }
        try {
            scenario.apply(student);
        } catch (RuntimeException ex) {
            log.warn("Demo scenario for {} stopped: {}", email, ex.getMessage());
        }
    }

    private AuthenticatedUser ensureStudentAccount(String email) {
        return transactionTemplate.execute(status -> {
            Student student = students.findByEmailIgnoreCase(email).orElse(null);
            if (student == null) {
                return null;
            }
            UserAccount account = users.findByEmailIgnoreCase(email).orElseGet(() -> {
                Instant now = clock.instant();
                UserAccount created = new UserAccount(email, passwordEncoder.encode(DEMO_PASSWORD), Role.STUDENT,
                        AccountStatus.ACTIVE, student);
                created.activate(now);
                student.markRegistered(now);
                return users.save(created);
            });
            return new AuthenticatedUser(account.getId(), account.getEmail(), Role.STUDENT, student.getId());
        });
    }

    private UUID certification(AuthenticatedUser student, String title, String issuer, String domain,
                               LocalDate obtainedAt) {
        UUID id = dossierService.createCertification(student, new CertificationCreateRequest(title, issuer, domain,
                obtainedAt, 40, obtainedAt.plusYears(3), "Compétences validées : " + domain.toLowerCase())).id();
        upload(student, id, DossierType.CERTIFICATION, DocumentKind.CERTIFICATE_PROOF,
                List.of("Certificat : " + title, "Organisme : " + issuer, "Date d'obtention : " + obtainedAt));
        submissionService.submit(student, id, DossierType.CERTIFICATION);
        return id;
    }

    private UUID internship(AuthenticatedUser student, String title, String organization, LocalDate endDate) {
        LocalDate startDate = endDate.minusMonths(3).plusDays(1);
        UUID id = dossierService.createInternship(student, new InternshipCreateRequest(title, organization,
                "Direction informatique", startDate, endDate,
                "Analyse du besoin, conception, développement et présentation des résultats.",
                "Travail en équipe, méthodes agiles, outils professionnels", "Encadrant " + organization)).id();
        List<String> lines = List.of("Stage : " + title, "Organisme : " + organization,
                "Période : du " + startDate + " au " + endDate);
        for (DocumentKind kind : DocumentKind.requiredFor(DossierType.INTERNSHIP)) {
            upload(student, id, DossierType.INTERNSHIP, kind, lines);
        }
        submissionService.submit(student, id, DossierType.INTERNSHIP);
        return id;
    }

    private void upload(AuthenticatedUser student, UUID dossierId, DossierType type, DocumentKind kind,
                        List<String> lines) {
        byte[] pdf = DemoPdfFactory.create(kind.getLabel(), lines);
        String filename = kind.name().toLowerCase().replace('_', '-') + ".pdf";
        documentService.upload(student, dossierId, type, kind, new InMemoryPdfFile(filename, pdf));
    }

    private void approve(AuthenticatedUser reviewer, UUID dossierId) {
        reviewService.decide(reviewer, dossierId, DossierStatus.APPROVED, null);
    }

    @FunctionalInterface
    private interface DemoScenario {
        void apply(AuthenticatedUser student);
    }
}
