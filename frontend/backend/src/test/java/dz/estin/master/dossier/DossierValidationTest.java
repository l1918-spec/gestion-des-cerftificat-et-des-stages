package dz.estin.master.dossier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import dz.estin.master.common.api.ErrorDetail;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;

class DossierValidationTest {

    private static final LocalDate TODAY = LocalDate.of(2026, 12, 16);

    @Test
    void completeCertificationIsSubmittable() {
        Certification certification = certification("Cisco Network Security", "Cisco", LocalDate.of(2026, 10, 12));
        assertTrue(certification.validateForSubmission(TODAY).isEmpty());
    }

    @Test
    void certificationRequiresIssuerDomainAndPastDate() {
        Certification certification = new Certification(null, "AWS Cloud Practitioner");
        certification.setObtainedAt(TODAY.plusDays(1));
        List<String> fields = fields(certification.validateForSubmission(TODAY));
        assertTrue(fields.contains("issuer"));
        assertTrue(fields.contains("domain"));
        assertTrue(fields.contains("obtainedAt"));
    }

    @Test
    void certificationExpiryMustFollowObtentionDate() {
        Certification certification = certification("CEH", "EC-Council", LocalDate.of(2026, 5, 1));
        certification.setExpiresAt(LocalDate.of(2026, 4, 1));
        assertEquals(List.of("expiresAt"), fields(certification.validateForSubmission(TODAY)));
    }

    @Test
    void certificationFingerprintIgnoresCaseAccentsAndPunctuation() {
        Certification first = certification("Sécurité Réseau", "Cisco", LocalDate.of(2026, 10, 12));
        Certification second = certification("  securite   reseau!", "CISCO", LocalDate.of(2026, 10, 12));
        first.refreshFingerprint();
        second.refreshFingerprint();
        assertEquals(first.getFingerprint(), second.getFingerprint());
    }

    @Test
    void internshipMustBeFinishedAndCoherent() {
        Internship internship = new Internship(null, "Stage en développement");
        internship.setOrganization("Sonatrach");
        internship.setStartDate(LocalDate.of(2026, 7, 1));
        internship.setEndDate(TODAY.plusMonths(1));
        internship.setMissions("Développement d'une API");
        assertEquals(List.of("endDate"), fields(internship.validateForSubmission(TODAY)));
    }

    @Test
    void internshipDurationIsInclusive() {
        Internship internship = new Internship(null, "Stage");
        internship.setStartDate(LocalDate.of(2026, 2, 1));
        internship.setEndDate(LocalDate.of(2026, 2, 28));
        assertEquals(Long.valueOf(28), internship.getDurationDays());
    }

    @Test
    void internshipOverlapDetection() {
        Internship first = internshipBetween(LocalDate.of(2026, 2, 1), LocalDate.of(2026, 4, 30));
        Internship overlapping = internshipBetween(LocalDate.of(2026, 4, 1), LocalDate.of(2026, 6, 30));
        Internship later = internshipBetween(LocalDate.of(2026, 5, 1), LocalDate.of(2026, 6, 30));
        assertTrue(first.overlaps(overlapping));
        assertFalse(first.overlaps(later));
    }

    private static Certification certification(String title, String issuer, LocalDate obtainedAt) {
        Certification certification = new Certification(null, title);
        certification.setIssuer(issuer);
        certification.setDomain("Cybersécurité");
        certification.setObtainedAt(obtainedAt);
        return certification;
    }

    private static Internship internshipBetween(LocalDate start, LocalDate end) {
        Internship internship = new Internship(null, "Stage");
        internship.setOrganization("ESTIN");
        internship.setStartDate(start);
        internship.setEndDate(end);
        return internship;
    }

    private static List<String> fields(List<ErrorDetail> errors) {
        return errors.stream().map(ErrorDetail::field).toList();
    }
}
