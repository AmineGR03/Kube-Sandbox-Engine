package dev.kubesandbox.clinic;

import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

public class BookingException extends ResponseStatusException {

    public BookingException(HttpStatus status, String reason) {
        super(status, reason);
    }
}
