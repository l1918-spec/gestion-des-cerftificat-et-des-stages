package dz.estin.master.student.dto;

import dz.estin.master.student.Student;
import java.time.Instant;
import java.util.UUID;

public record StudentProfile(
        UUID id,
        String matricule,
        String firstName,
        String lastName,
        String email,
        String program,
        String specialty,
        String academicYear,
        Instant registeredAt) {

    public static StudentProfile from(Student student) {
        return new StudentProfile(student.getId(), student.getMatricule(), student.getFirstName(),
                student.getLastName(), student.getEmail(), student.getProgram(), student.getSpecialty(),
                student.getAcademicYear(), student.getRegisteredAt());
    }
}
