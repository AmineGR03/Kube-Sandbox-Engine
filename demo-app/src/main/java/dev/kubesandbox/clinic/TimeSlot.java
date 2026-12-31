package dev.kubesandbox.clinic;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

@Entity
@Table(name = "time_slots")
public class TimeSlot {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String doctor;
    private String specialty;
    private LocalDateTime startsAt;

    protected TimeSlot() {
    }

    public TimeSlot(String doctor, String specialty, LocalDateTime startsAt) {
        this.doctor = doctor;
        this.specialty = specialty;
        this.startsAt = startsAt;
    }

    public Long getId() {
        return id;
    }

    public LocalDateTime getStartsAt() {
        return startsAt;
    }
}
