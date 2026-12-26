package dz.estin.master.dossier;

import dz.estin.master.common.api.ErrorDetail;
import dz.estin.master.common.util.Text;
import dz.estin.master.student.Student;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.PrimaryKeyJoinColumn;
import jakarta.persistence.Table;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "internships")
@PrimaryKeyJoinColumn(name = "id")
public class Internship extends Dossier {

    @Column(length = 200)
    private String organization;

    @Column(length = 150)
    private String department;

    @Column(name = "start_date")
    private LocalDate startDate;

    @Column(name = "end_date")
    private LocalDate endDate;

    @Column(columnDefinition = "text")
    private String missions;

    @Column(columnDefinition = "text")
    private String skills;

    @Column(name = "supervisor_name", length = 150)
    private String supervisor;

    protected Internship() {
    }

    public Internship(Student student, String title) {
        super(student, DossierType.INTERNSHIP, title);
    }

    public static String fingerprintOf(String organization, LocalDate startDate, LocalDate endDate) {
        return String.join("|", Text.normalizeKey(organization),
                startDate == null ? "" : startDate.toString(),
                endDate == null ? "" : endDate.toString());
    }

    public Long getDurationDays() {
        if (startDate == null || endDate == null || endDate.isBefore(startDate)) {
            return null;
        }
        return ChronoUnit.DAYS.between(startDate, endDate) + 1;
    }

    public boolean overlaps(Internship other) {
        if (startDate == null || endDate == null || other.startDate == null || other.endDate == null) {
            return false;
        }
        return !startDate.isAfter(other.endDate) && !other.startDate.isAfter(endDate);
    }

    public String organizationKey() {
        return Text.normalizeKey(organization);
    }

    @Override
    protected String computeFingerprint() {
        return fingerprintOf(organization, startDate, endDate);
    }

    @Override
    public List<ErrorDetail> validateForSubmission(LocalDate today) {
        List<ErrorDetail> errors = new ArrayList<>();
        if (Text.isBlank(getTitle())) {
            errors.add(new ErrorDetail("title", "L'intitulé ou le sujet est obligatoire."));
        }
        if (Text.isBlank(organization)) {
            errors.add(new ErrorDetail("organization", "L'organisme d'accueil est obligatoire."));
        }
        if (startDate == null) {
            errors.add(new ErrorDetail("startDate", "La date de début est obligatoire."));
        }
        if (endDate == null) {
            errors.add(new ErrorDetail("endDate", "La date de fin est obligatoire."));
        } else if (endDate.isAfter(today)) {
            errors.add(new ErrorDetail("endDate", "Le stage doit être terminé pour être déclaré."));
        }
        if (startDate != null && endDate != null && endDate.isBefore(startDate)) {
            errors.add(new ErrorDetail("endDate", "La date de fin doit suivre la date de début."));
        }
        if (Text.isBlank(missions)) {
            errors.add(new ErrorDetail("missions", "Les missions et objectifs sont obligatoires."));
        }
        return errors;
    }

    public String getOrganization() {
        return organization;
    }

    public void setOrganization(String organization) {
        this.organization = organization;
    }

    public String getDepartment() {
        return department;
    }

    public void setDepartment(String department) {
        this.department = department;
    }

    public LocalDate getStartDate() {
        return startDate;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
    }

    public LocalDate getEndDate() {
        return endDate;
    }

    public void setEndDate(LocalDate endDate) {
        this.endDate = endDate;
    }

    public String getMissions() {
        return missions;
    }

    public void setMissions(String missions) {
        this.missions = missions;
    }

    public String getSkills() {
        return skills;
    }

    public void setSkills(String skills) {
        this.skills = skills;
    }

    public String getSupervisor() {
        return supervisor;
    }

    public void setSupervisor(String supervisor) {
        this.supervisor = supervisor;
    }
}
