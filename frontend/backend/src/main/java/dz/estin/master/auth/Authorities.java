package dz.estin.master.auth;

public final class Authorities {

    public static final String STAFF = "hasAnyRole('REVIEWER','ADMIN','SUPER_ADMIN')";
    public static final String ADMIN = "hasAnyRole('ADMIN','SUPER_ADMIN')";
    public static final String SUPER_ADMIN = "hasRole('SUPER_ADMIN')";

    private Authorities() {
    }
}
