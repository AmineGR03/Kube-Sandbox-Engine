package dev.kubesandbox.clinic;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record BookingRequest(
        @NotNull Long slotId,
        @NotBlank @Size(max = 100) String patientName,
        @Size(max = 255) String reason) {
}
