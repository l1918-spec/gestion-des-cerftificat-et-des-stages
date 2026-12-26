package dz.estin.master.eligibility;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "eligibility_settings")
public class EligibilitySettings {

    public static final short SINGLETON_ID = 1;

    @Id
    private Short id;

    @Column(nullable = false)
    private int threshold;

    @Column(name = "updated_by")
    private UUID updatedBy;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    protected EligibilitySettings() {
    }

    public void update(int newThreshold, UUID by, Instant now) {
        threshold = newThreshold;
        updatedBy = by;
        updatedAt = now;
    }

    public int getThreshold() {
        return threshold;
    }

    public UUID getUpdatedBy() {
        return updatedBy;
    }

    public Instant getUpdatedAt() {
        return updatedAt;
    }
}
