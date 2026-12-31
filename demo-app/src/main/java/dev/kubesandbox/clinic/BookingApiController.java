package dev.kubesandbox.clinic;

import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class BookingApiController {

    public record BookingResponse(UUID reference) {
    }

    private final BookingService service;

    public BookingApiController(BookingService service) {
        this.service = service;
    }

    @GetMapping("/slots")
    public List<SlotView> slots() {
        return service.upcomingSlots();
    }

    @PostMapping("/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    public BookingResponse book(@Valid @RequestBody BookingRequest request) {
        return new BookingResponse(service.book(request));
    }

    @DeleteMapping("/appointments/{reference}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void cancel(@PathVariable UUID reference) {
        service.cancel(reference);
    }
}
