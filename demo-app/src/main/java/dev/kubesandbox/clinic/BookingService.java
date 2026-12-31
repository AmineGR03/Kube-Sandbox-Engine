package dev.kubesandbox.clinic;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class BookingService {

    private final TimeSlotRepository slots;
    private final AppointmentRepository appointments;

    public BookingService(TimeSlotRepository slots, AppointmentRepository appointments) {
        this.slots = slots;
        this.appointments = appointments;
    }

    public List<SlotView> upcomingSlots() {
        return slots.findUpcoming(LocalDateTime.now());
    }

    /**
     * No "is it free?" check first: two requests could both pass it. The insert goes straight
     * to the database, whose unique constraint lets exactly one through.
     */
    public UUID book(BookingRequest request) {
        TimeSlot slot = slots.findById(request.slotId())
                .orElseThrow(() -> new BookingException(HttpStatus.NOT_FOUND, "This slot does not exist."));
        if (slot.getStartsAt().isBefore(LocalDateTime.now())) {
            throw new BookingException(HttpStatus.CONFLICT, "This slot is in the past.");
        }
        try {
            return appointments.saveAndFlush(new Appointment(slot, request.patientName(), request.reason()))
                    .getReference();
        } catch (DataIntegrityViolationException e) {
            throw new BookingException(HttpStatus.CONFLICT, "This slot has just been booked.");
        }
    }

    public void cancel(UUID reference) {
        Appointment appointment = appointments.findById(reference)
                .orElseThrow(() -> new BookingException(HttpStatus.NOT_FOUND, "No appointment has this reference."));
        appointments.delete(appointment);
    }
}
