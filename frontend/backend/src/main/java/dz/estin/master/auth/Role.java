package dz.estin.master.auth;

public enum Role {
    STUDENT,
    REVIEWER,
    ADMIN,
    SUPER_ADMIN;

    public boolean isStaff() {
        return this != STUDENT;
    }
}
