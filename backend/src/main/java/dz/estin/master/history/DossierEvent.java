package dz.estin.master.history;

import dz.estin.master.auth.Role;
import dz.estin.master.common.domain.BaseEntity;
import dz.estin.master.dossier.DossierStatus;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "dossier_events")
public class DossierEvent extends BaseEntity {

    @Column(name = "dossier_id", nullable = false, updatable = false)
    private UUID dossierId;

    @Column(name = "student_id", nullable = false, updatable = false)
    private UUID studentId;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 40, updatable = false)
    private DossierAction action;

    @Enumerated(EnumType.STRING)
    @Column(name = "from_status", length = 20, updatable = false)
    private DossierStatus fromStatus;

    @Enumerated(EnumType.STRING)
    @Column(name = "to_status", length = 20, updatable = false)
    private DossierStatus toStatus;

    @Column(columnDefinition = "text", updatable = false)
    private String reason;

    @Column(name = "actor_id", updatable = false)
    private UUID actorId;

    @Enumerated(EnumType.STRING)
    @Column(name = "actor_role", length = 20, updatable = false)
    private Role actorRole;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(columnDefinition = "jsonb", updatable = false)
    private String snapshot;

    protected DossierEvent() {
    }

    public DossierEvent(UUID dossierId, UUID studentId, DossierAction action, DossierStatus fromStatus,
                        DossierStatus toStatus, String reason, UUID actorId, Role actorRole, String snapshot) {
        this.dossierId = dossierId;
        this.studentId = studentId;
        this.action = action;
        this.fromStatus = fromStatus;
        this.toStatus = toStatus;
        this.reason = reason;
        this.actorId = actorId;
        this.actorRole = actorRole;
        this.snapshot = snapshot;
    }

    public UUID getDossierId() {
        return dossierId;
    }

    public UUID getStudentId() {
        return studentId;
    }

    public DossierAction getAction() {
        return action;
    }

    public DossierStatus getFromStatus() {
        return fromStatus;
    }

    public DossierStatus getToStatus() {
        return toStatus;
    }

    public String getReason() {
        return reason;
    }

    public UUID getActorId() {
        return actorId;
    }

    public Role getActorRole() {
        return actorRole;
    }

    public String getSnapshot() {
        return snapshot;
    }
}
