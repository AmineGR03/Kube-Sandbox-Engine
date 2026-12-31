package dev.kubesandbox.clinic;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import java.time.Instant;
import java.util.UUID;
import org.springframework.data.domain.Persistable;

@Entity
@Table(name = "appointments")
public class Appointment implements Persistable<UUID> {

    @Id
    private UUID reference;
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "slot_id")
    private TimeSlot slot;
    private String patientName;
    private String reason;
    private Instant createdAt;

    // The id is assigned here, not by the database, so JPA must be told the row is new.
    @Transient
    private boolean isNew;

    protected Appointment() {
    }

    public Appointment(TimeSlot slot, String patientName, String reason) {
        this.reference = UUID.randomUUID();
        this.slot = slot;
        this.patientName = patientName;
        this.reason = reason;
        this.createdAt = Instant.now();
        this.isNew = true;
    }

    public UUID getReference() {
        return reference;
    }

    @Override
    public UUID getId() {
        return reference;
    }

    @Override
    public boolean isNew() {
        return isNew;
    }
}
