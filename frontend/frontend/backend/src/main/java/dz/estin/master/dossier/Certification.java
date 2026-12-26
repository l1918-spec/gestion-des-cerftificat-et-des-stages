package dz.estin.master.dossier;

import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.util.Text;
import dz.estin.master.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "certifications")
@PrimaryKeyJoinColumn(name = "id")
public class Certification extends Dossier {

    @Column(length = 200)
    private String issuer;

    @Column(length = 150)
    private String domain;

    @Column(name = "obtained_at")
    private LocalDate obtainedAt;

    @Column(name = "duration_hours")
    private Integer durationHours;

    @Column(name = "expires_at")
    private LocalDate expiresAt;

    @Column(columnDefinition = "text")
    private String description;

    protected Certification() {
    }

    public Certification(Student student, String title) {
        super(student, DossierType.CERTIFICATION, title);
    }

    public static String fingerprintOf(String title, String issuer, LocalDate obtainedAt) {
        return String.join("|", Text.normalizeKey(title), Text.normalizeKey(issuer),
                obtainedAt == null ? "" : obtainedAt.toString());
    }

    public String similarityKey() {
        return Text.normalizeKey(getTitle()) + "|" + Text.normalizeKey(issuer);
    }

    @Override
    protected String computeFingerprint() {
        return fingerprintOf(getTitle(), issuer, obtainedAt);
    }

    @Override
    public List<ErrorDetail> validateForSubmission(LocalDate today) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (Text.isBlank(getTitle())) {
            errors.add(new ErrorDetail("title", "L'intitulé est obligatoire."));
        }
        if (Text.isBlank(issuer)) {
            errors.add(new ErrorDetail("issuer", "L'organisme certificateur est obligatoire."));
        }
        if (Text.isBlank(domain)) {
            errors.add(new ErrorDetail("domain", "Le domaine ou la spécialité est obligatoire."));
        }
        if (obtainedAt == null) {
            errors.add(new ErrorDetail("obtainedAt", "La date d'obtention est obligatoire."));
        } else if (obtainedAt.isAfter(today)) {
            errors.add(new ErrorDetail("obtainedAt", "La date d'obtention ne peut pas être dans le futur."));
        }
        if (obtainedAt != null && expiresAt != null && expiresAt.isBefore(obtainedAt)) {
            errors.add(new ErrorDetail("expiresAt", "La date d'expiration doit suivre la date d'obtention."));
        }
        return errors;
    }

    public String getIssuer() {
        return issuer;
    }

    public void setIssuer(String issuer) {
        this.issuer = issuer;
    }

    public String getDomain() {
        return domain;
    }

    public void setDomain(String domain) {
        this.domain = domain;
    }

    public LocalDate getObtainedAt() {
        return obtainedAt;
    }

    public void setObtainedAt(LocalDate obtainedAt) {
        this.obtainedAt = obtainedAt;
    }

    public Integer getDurationHours() {
        return durationHours;
    }

    public void setDurationHours(Integer durationHours) {
        this.durationHours = durationHours;
    }

    public LocalDate getExpiresAt() {
        return expiresAt;
    }

    public void setExpiresAt(LocalDate expiresAt) {
        this.expiresAt = expiresAt;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }
}
