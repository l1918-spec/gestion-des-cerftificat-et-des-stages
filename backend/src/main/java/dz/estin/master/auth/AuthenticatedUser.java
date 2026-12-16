package dz.estin.master.auth;

import dz.estin.master.common.exception.ApiException;
import java.io.Serializable;
import java.util.UUID;

public record AuthenticatedUser(UUID id, String email, Role role, UUID studentId) implements Serializable {

    public boolean isStaff() {
        return role.isStaff();
    }

    public UUID requireStudentId() {
        if (studentId == null) {
            throw ApiException.forbidden("Cette action est réservée aux étudiants.");
        }
        return studentId;
    }
}
