package dev.kubesandbox.clinic;

import java.time.LocalDateTime;

/** What the public sees: whether a slot is taken, never by whom. */
public record SlotView(Long id, String doctor, String specialty, LocalDateTime startsAt, boolean booked) {
}
