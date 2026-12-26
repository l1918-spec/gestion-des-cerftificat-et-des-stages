package dz.estin.master.student;

import dz.estin.master.common.domain.BaseEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import java.time.Instant;

@Entity
@Table(name = "students")
public class Student extends BaseEntity {

    @Column(nullable = false, unique = true, length = 32)
    private String matricule;

    @Column(name = "first_name", nullable = false, length = 100)
    private String firstName;

    @Column(name = "last_name", nullable = false, length = 100)
    private String lastName;

    @Column(nullable = false, unique = true, length = 190)
    private String email;

    @Column(length = 100)
    private String program;

    @Column(length = 100)
    private String specialty;

    @Column(name = "academic_year", length = 20)
    private String academicYear;

    @Column(name = "registered_at")
    private Instant registeredAt;

    protected Student() {
    }

    public Student(String matricule, String firstName, String lastName, String email,
                   String program, String specialty, String academicYear) {
        this.matricule = matricule;
        updateProfile(firstName, lastName, email, program, specialty, academicYear);
    }

    public void updateProfile(String firstName, String lastName, String email,
                              String program, String specialty, String academicYear) {
        this.firstName = firstName;
        this.lastName = lastName;
        this.email = email;
        this.program = program;
        this.specialty = specialty;
        this.academicYear = academicYear;
    }

    public void markRegistered(Instant at) {
        if (registeredAt == null) {
            registeredAt = at;
        }
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public String getMatricule() {
        return matricule;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public String getEmail() {
        return email;
    }

    public String getProgram() {
        return program;
    }

    public String getSpecialty() {
        return specialty;
    }

    public String getAcademicYear() {
        return academicYear;
    }

    public Instant getRegisteredAt() {
        return registeredAt;
    }
}
